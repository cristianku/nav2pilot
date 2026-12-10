package com.cristianku.nav2pilot.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cristianku.nav2pilot.AppContainer
import com.cristianku.nav2pilot.data.DeviceRepository
import com.cristianku.nav2pilot.data.Favorite
import com.cristianku.nav2pilot.data.FavoritesRepository
import com.cristianku.nav2pilot.geocode.PlaceSearch
import com.cristianku.nav2pilot.mapbox.MapboxSetup
import com.cristianku.nav2pilot.mapbox.MapboxTokenCheck
import com.cristianku.nav2pilot.mapbox.MapboxTokenRules
import com.cristianku.nav2pilot.mapbox.RoutePlanning
import com.cristianku.nav2pilot.mapbox.RoutePreview
import com.cristianku.nav2pilot.mapbox.RouteShaping
import com.cristianku.nav2pilot.mapbox.RouteWaypoint
import com.cristianku.nav2pilot.model.BackendKind
import com.cristianku.nav2pilot.model.Destination
import com.cristianku.nav2pilot.model.CoordinateRules
import com.cristianku.nav2pilot.model.DongleIdRules
import com.cristianku.nav2pilot.model.LatLng
import com.cristianku.nav2pilot.model.PairedDevice
import com.cristianku.nav2pilot.places.MapArea
import com.cristianku.nav2pilot.places.OverpassPlaces
import com.cristianku.nav2pilot.places.Place
import com.cristianku.nav2pilot.parsing.CoordinateParser
import com.cristianku.nav2pilot.parsing.ShareTextParser
import com.cristianku.nav2pilot.places.PlaceCategory
import com.cristianku.nav2pilot.places.PlaceInfo
import com.cristianku.nav2pilot.places.PlaceInfoLookup
import com.cristianku.nav2pilot.resolve.DestinationResolver
import com.cristianku.nav2pilot.resolve.ResolveOutcome
import com.cristianku.nav2pilot.security.JwtInfo
import com.cristianku.nav2pilot.security.TokenStore
import com.cristianku.nav2pilot.transport.CommaAthenaTransport
import com.cristianku.nav2pilot.transport.DemoAccount
import com.cristianku.nav2pilot.transport.DestinationSender
import com.cristianku.nav2pilot.transport.DeviceStatus
import com.cristianku.nav2pilot.transport.TransportError
import com.cristianku.nav2pilot.transport.TransportErrorText
import com.cristianku.nav2pilot.transport.TransportRegistry
import com.cristianku.nav2pilot.transport.TransportResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import com.cristianku.nav2pilot.places.ParkingAvailability
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.security.GeneralSecurityException

sealed class ConnectionState {
    object Unknown : ConnectionState()
    object Checking : ConnectionState()
    data class Online(val status: DeviceStatus) : ConnectionState()
    data class Unreachable(val message: String) : ConnectionState()
}

data class SendFeedback(
    val success: Boolean,
    val message: String,
    val timeMillis: Long,
)

data class MainUiState(
    val voiceRequest: Int = 0,
    val voiceQuery: String = "",
    val destination: Destination? = null,
    val destinationSource: String = "",
    val resolving: Boolean = false,
    val resolveError: String = "",
    val choices: List<Destination> = emptyList(),
    /** Places matching the text being typed, shown under the search field. */
    val suggestions: List<Destination> = emptyList(),
    /** Where the last search looked first, for the distances of its results; null when unknown. */
    val searchCenter: LatLng? = null,
    /** Opening hours, phone and website of the search results and the destination, by [Destination.osmId]. */
    val placeInfo: Map<String, PlaceInfo> = emptyMap(),
    val connection: ConnectionState = ConnectionState.Unknown,
    val sending: Boolean = false,
    val feedback: SendFeedback? = null,
    val hasToken: Boolean = false,
    val tokenExpirySeconds: Long? = null,
    val accountEmail: String = "",
    val accountBusy: Boolean = false,
    val accountMessage: String = "",
    val tokenDialogVisible: Boolean = false,
    val refreshingDevices: Boolean = false,
    val devicesMessage: String = "",
    val geocoderAvailable: Boolean = true,
    val hasMapboxToken: Boolean = false,
    val mapboxBusy: Boolean = false,
    val mapboxMessage: String = "",
    val mapboxDialogVisible: Boolean = false,
    // route preview on the Mapbox map
    val routePlanningAvailable: Boolean = false,
    /** The Mapbox public token for the map tiles; "" without one. */
    val mapboxMapToken: String = "",
    val routes: List<RoutePreview> = emptyList(),
    val selectedRouteIndex: Int = 0,
    val stops: List<Destination> = emptyList(),
    val routesLoading: Boolean = false,
    val routesMessage: String = "",
    val origin: LatLng? = null,
    /** Live phone position, independent of the origin of an already calculated route. */
    val phonePosition: LatLng? = null,
    val locating: Boolean = false,
    val locationUnavailable: Boolean = false,
    /** True while the preview waits for the location permission, which only the screen can ask for. */
    val locationPermissionNeeded: Boolean = false,
    /** Incremented when the map should be brought to front (share received, favorite picked). */
    val showSendTabRequest: Int = 0,
    /** Incremented when the map should move to the phone's position (the recentre button). */
    val recenterRequest: Int = 0,
    // points of interest from OpenStreetMap on the map
    /** The category shown (or being looked up), null when the places are hidden. */
    val placesCategory: PlaceCategory? = null,
    val places: List<Place> = emptyList(),
    val placesLoading: Boolean = false,
    /** The part of the map that was in view when the places were looked up, null when they are hidden. */
    val placesArea: MapArea? = null,
    /** Why no places are shown: none found, or OpenStreetMap could not answer. */
    val placesMessage: String = "",
    /** Incremented with each new placesMessage, so that the screen shows it once. */
    val placesMessageRequest: Int = 0,
)

class MainViewModel(
    private val resolver: DestinationResolver,
    private val placeSearch: PlaceSearch,
    private val transports: TransportRegistry,
    private val commaTransport: CommaAthenaTransport,
    private val tokenStore: TokenStore,
    private val favoritesRepository: FavoritesRepository,
    private val deviceRepository: DeviceRepository,
    private val ioDispatcher: CoroutineDispatcher,
    private val mapbox: MapboxSetup? = null,
    private val routePlanning: RoutePlanning? = null,
    private val places: OverpassPlaces? = null,
    /** Photon: the suggestions while typing. Null in tests that do not need them. */
    private val suggestionSearch: PlaceSearch? = null,
    /** Opening hours and the like of the results, from OpenStreetMap; null in tests that do not need them. */
    private val placeInfoLookup: PlaceInfoLookup? = null,
    private val parking: ParkingAvailability? = null,
    private val clock: () -> Long = { System.currentTimeMillis() },
    val placeMedia: com.cristianku.nav2pilot.places.PlaceMedia? = null,
) : ViewModel() {

    private val state = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = state

    val favorites: StateFlow<List<Favorite>> = favoritesRepository.favorites
    private var parkingOsm = emptyList<Place>()

    suspend fun refreshParking(area: MapArea) {
        val service = parking ?: return
        fun sameSearch() = state.value.placesCategory == PlaceCategory.PARKING &&
            state.value.placesArea == area && !state.value.placesLoading
        if (!sameSearch()) return
        val updated = service.placesIn(area.limitedTo(PLACES_MAX_HALF_METERS))
        if (sameSearch()) state.value = state.value.copy(places = ParkingAvailability.merge(updated, parkingOsm))
    }
    val shortcuts = favoritesRepository.shortcuts
    val recentSent = favoritesRepository.recentSent
    fun setShortcut(slot: String, place: Destination?) = favoritesRepository.setShortcut(slot, place)
    fun clearRecent() = favoritesRepository.clearRecent()
    val devices: StateFlow<List<PairedDevice>> = deviceRepository.devices
    val selectedDongleId: StateFlow<String> = deviceRepository.selectedDongleId

    // the Mapbox token goes with every destination, before it, so the first route request of the car already uses it
    private val sender = DestinationSender(transports) { loadMapboxToken() }

    private var resolveJob: Job? = null
    private var connectionJob: Job? = null
    private var routesJob: Job? = null
    private var placesJob: Job? = null
    private var suggestJob: Job? = null

    // the part of the map in view: where searches look when the phone's position is unknown
    private var mapArea: MapArea? = null

    init {
        state.value = state.value.copy(
            geocoderAvailable = placeSearch.isAvailable() || suggestionSearch != null,
            routePlanningAvailable = routePlanning != null && mapbox != null,
        )
        viewModelScope.launch {
            refreshTokenState()
            checkConnection()
        }
    }

    // ---- destination input ----

    fun handleShare(text: String, subject: String) {
        val near = searchCenter()
        startResolve { resolver.resolveShared(text, subject, near) }
        requestSendTab()
    }

    fun handleLink(link: String) {
        val near = searchCenter()
        startResolve { resolver.resolveLink(link, "", "", DestinationResolver.SOURCE_LINK, near) }
        requestSendTab()
    }

    fun search(text: String) {
        val near = searchCenter()
        state.value = state.value.copy(searchCenter = near)
        startResolve { resolver.resolveTyped(text, near) }
    }

    /** Assistant only brings up candidates, even for an unambiguous address. */
    fun voiceSearch(text: String) {
        val query = text.trim().take(500)
        state.value = state.value.copy(voiceRequest = state.value.voiceRequest + 1, voiceQuery = query)
        requestSendTab()
        if (query.isBlank()) {
            resolveJob?.cancel()
            dismissChoices()
            state.value = state.value.copy(resolving = false)
            return
        }
        val near = searchCenter()
        state.value = state.value.copy(searchCenter = near)
        startResolve {
            when (val result = resolver.resolveTyped(query, near)) {
                is ResolveOutcome.Resolved -> ResolveOutcome.Choices(query, listOf(result.destination))
                else -> result
            }
        }
    }

    /** The text in the search field changed: after a short pause, the places that match it, the nearest first. */
    fun typeSearch(text: String) {
        suggestJob?.cancel()
        val search = suggestionSearch
        val query = text.trim()
        if (search == null || !isPlaceName(query)) {
            state.value = state.value.copy(suggestions = emptyList())
            return
        }
        suggestJob = viewModelScope.launch {
            delay(SUGGEST_DELAY_MILLIS)
            val near = searchCenter()
            var found: List<Destination>
            try {
                found = search.search(query, MAX_SUGGESTIONS, near)
            } catch (error: IOException) {
                // only a hint: the search key gives the error
                found = emptyList()
            }
            state.value = state.value.copy(suggestions = found, searchCenter = near)
        }
    }

    /** The map moved; [area] is the part in view. */
    fun mapAreaChanged(area: MapArea) {
        mapArea = area
    }

    /** Where searches look first: the phone's last position, else the middle of the map if it shows a region. */
    private fun searchCenter(): LatLng? {
        val phone = routePlanning?.location?.lastKnownLocation()
        if (phone != null) {
            return phone
        }
        val area = mapArea ?: return null
        val center = area.center()
        if (RouteShaping.distanceMeters(center, LatLng(area.north, area.east)) > SEARCH_MAP_MAX_HALF_DIAGONAL_METERS) {
            return null
        }
        return center
    }

    fun chooseCandidate(destination: Destination) {
        resolveJob?.cancel()
        suggestJob?.cancel()
        state.value = state.value.copy(
            destination = destination,
            destinationSource = DestinationResolver.SOURCE_SEARCH,
            resolving = false,
            choices = emptyList(),
            suggestions = emptyList(),
            resolveError = "",
            feedback = null,
        )
        destinationChanged()
    }

    fun selectFavorite(favorite: Favorite) {
        resolveJob?.cancel()
        state.value = state.value.copy(
            destination = favorite.destination,
            destinationSource = DestinationResolver.SOURCE_FAVORITE,
            choices = emptyList(),
            suggestions = emptyList(),
            resolving = false,
            resolveError = "",
            feedback = null,
        )
        destinationChanged()
        requestSendTab()
    }

    /** Send button on a favorite: select it (brings the Send tab up, where the feedback shows) and send it. */
    fun sendFavorite(favorite: Favorite) {
        if (state.value.sending) {
            return
        }
        selectFavorite(favorite)
        sendDestination()
    }

    /** Long press on the map with no destination yet: that point becomes the destination. */
    fun pickOnMap(latitude: Double, longitude: Double) {
        if (!CoordinateRules.isValid(latitude, longitude)) {
            return
        }
        resolveJob?.cancel()
        state.value = state.value.copy(
            destination = Destination(latitude = latitude, longitude = longitude, name = "Dropped pin"),
            destinationSource = DestinationResolver.SOURCE_MAP,
            choices = emptyList(),
            suggestions = emptyList(),
            resolving = false,
            resolveError = "",
            feedback = null,
        )
        destinationChanged()
    }

    /** Closes the search results without choosing one. */
    fun dismissChoices() {
        suggestJob?.cancel()
        state.value = state.value.copy(choices = emptyList(), suggestions = emptyList(), resolveError = "")
    }

    fun clearSelection() {
        resolveJob?.cancel()
        state.value = state.value.copy(
            destination = null,
            destinationSource = "",
            choices = emptyList(),
            suggestions = emptyList(),
            resolving = false,
            resolveError = "",
            feedback = null,
        )
        destinationChanged()
    }

    fun toggleFavorite() {
        state.value.destination?.let(::toggleFavorite)
    }

    fun toggleFavorite(destination: Destination) {
        val existing = favoritesRepository.findByLocation(destination)
        if (existing != null) {
            favoritesRepository.remove(existing.id)
        } else {
            favoritesRepository.add(destination)
        }
    }

    suspend fun favoriteParking(destination: Destination) = parking?.favorite(destination)

    suspend fun previewInfo(place: Place): PlaceInfo? = place.info ?: state.value.placeInfo[place.osmId]
        ?: placeInfoLookup?.lookup(listOf(place.toDestination()))?.get(place.osmId)

    fun removeFavorite(id: String) {
        favoritesRepository.remove(id)
    }

    private fun startResolve(block: suspend () -> ResolveOutcome) {
        resolveJob?.cancel()
        suggestJob?.cancel()
        state.value = state.value.copy(resolving = true, resolveError = "", choices = emptyList(), suggestions = emptyList())
        resolveJob = viewModelScope.launch {
            val outcome = block()
            applyOutcome(outcome)
        }
    }

    private fun applyOutcome(outcome: ResolveOutcome) {
        if (outcome is ResolveOutcome.Resolved) {
            state.value = state.value.copy(
                resolving = false,
                destination = outcome.destination,
                destinationSource = outcome.source,
                choices = emptyList(),
                suggestions = emptyList(),
                resolveError = "",
                feedback = null,
            )
            destinationChanged()
            return
        }
        if (outcome is ResolveOutcome.Choices) {
            state.value = state.value.copy(
                resolving = false,
                choices = outcome.candidates,
                resolveError = "",
            )
            lookUpInfo(outcome.candidates)
            return
        }
        if (outcome is ResolveOutcome.Failed) {
            state.value = state.value.copy(
                resolving = false,
                choices = emptyList(),
                suggestions = emptyList(),
                resolveError = outcome.reason,
            )
        }
    }

    private fun requestSendTab() {
        state.value = state.value.copy(showSendTabRequest = state.value.showSendTabRequest + 1)
    }

    // ---- device commands ----

    fun selectDevice(dongleId: String) {
        deviceRepository.select(dongleId)
        state.value = state.value.copy(connection = ConnectionState.Unknown, feedback = null)
        checkConnection()
    }

    fun checkConnection() {
        val device = deviceRepository.selectedDevice()
        if (device == null) {
            state.value = state.value.copy(connection = ConnectionState.Unknown)
            return
        }
        if (device.backend == BackendKind.COMMA_ATHENA && !state.value.hasToken) {
            state.value = state.value.copy(connection = ConnectionState.Unknown)
            return
        }
        connectionJob?.cancel()
        state.value = state.value.copy(connection = ConnectionState.Checking)
        connectionJob = viewModelScope.launch {
            val result = transports.forDevice(device).checkStatus(device)
            if (result is TransportResult.Ok) {
                state.value = state.value.copy(connection = ConnectionState.Online(result.value))
            } else if (result is TransportResult.Failed) {
                state.value = state.value.copy(connection = ConnectionState.Unreachable(TransportErrorText.describe(result.error)))
            }
        }
    }

    fun sendDestination() {
        val destination = state.value.destination ?: return
        val device = deviceRepository.selectedDevice() ?: return
        if (state.value.sending) {
            return
        }
        state.value = state.value.copy(sending = true, feedback = null)
        val waypoints = plannedWaypoints()
        viewModelScope.launch {
            val outcome = sender.send(device, destination, waypoints)
            if (outcome.success) favoritesRepository.recordSent(destination)
            state.value = state.value.copy(sending = false, feedback = SendFeedback(outcome.success, outcome.message, clock()))
        }
    }

    fun clearDestinationOnDevice() {
        val device = deviceRepository.selectedDevice() ?: return
        if (state.value.sending) {
            return
        }
        state.value = state.value.copy(sending = true, feedback = null)
        viewModelScope.launch {
            val result = transports.forDevice(device).clearDestination(device)
            val feedback: SendFeedback
            if (result is TransportResult.Ok) {
                feedback = SendFeedback(true, "Destination cleared on ${device.displayName()}.", clock())
            } else {
                val error = (result as TransportResult.Failed).error
                feedback = SendFeedback(false, TransportErrorText.describe(error), clock())
            }
            state.value = state.value.copy(sending = false, feedback = feedback)
        }
    }

    // ---- account and devices ----

    fun showTokenDialog() {
        state.value = state.value.copy(tokenDialogVisible = true, accountMessage = "")
    }

    fun hideTokenDialog() {
        state.value = state.value.copy(tokenDialogVisible = false, accountMessage = "")
    }

    /** Verifies [rawToken] against the comma API and stores it encrypted only when it is accepted. */
    fun saveToken(rawToken: String) {
        val token = TokenStore.normalize(rawToken)
        if (token.isEmpty()) {
            state.value = state.value.copy(accountMessage = "Paste a token first.")
            return
        }
        if (!JwtInfo.looksLikeJwt(token) && !DemoAccount.isDemoToken(token)) {
            state.value = state.value.copy(accountMessage = "This does not look like a JWT (three parts separated by dots).")
            return
        }
        state.value = state.value.copy(accountBusy = true, accountMessage = "")
        viewModelScope.launch {
            val result = commaTransport.verifyToken(token)
            if (result is TransportResult.Ok) {
                withContext(ioDispatcher) { tokenStore.save(token) }
                state.value = state.value.copy(
                    accountBusy = false,
                    tokenDialogVisible = false,
                    accountEmail = result.value.email,
                    accountMessage = "",
                )
                refreshTokenState()
                refreshDevices()
            } else {
                val error = (result as TransportResult.Failed).error
                state.value = state.value.copy(
                    accountBusy = false,
                    accountMessage = "Token not saved. " + TransportErrorText.describe(error),
                )
            }
        }
    }

    fun removeToken() {
        tokenStore.clear()
        state.value = state.value.copy(
            hasToken = false,
            tokenExpirySeconds = null,
            accountEmail = "",
            connection = ConnectionState.Unknown,
        )
    }

    fun refreshDevices() {
        if (state.value.refreshingDevices) {
            return
        }
        state.value = state.value.copy(refreshingDevices = true, devicesMessage = "")
        viewModelScope.launch {
            val result = commaTransport.listDevices()
            if (result is TransportResult.Ok) {
                deviceRepository.replaceAccountDevices(result.value)
                var message = "${result.value.size} device(s) on the comma account."
                if (result.value.isEmpty()) {
                    message = "No devices on this comma account."
                }
                state.value = state.value.copy(refreshingDevices = false, devicesMessage = message)
                checkConnection()
            } else {
                val error = (result as TransportResult.Failed).error
                state.value = state.value.copy(refreshingDevices = false, devicesMessage = TransportErrorText.describe(error))
            }
        }
    }

    /** Returns an error message, or "" when the device was added. */
    fun addManualDevice(dongleIdText: String, alias: String): String {
        val dongleId = DongleIdRules.normalize(dongleIdText)
        if (!DongleIdRules.isValid(dongleId)) {
            return "A dongle ID is 16 hexadecimal characters (0-9, a-f)."
        }
        val device = PairedDevice(
            dongleId = dongleId,
            alias = alias.trim(),
            backend = BackendKind.COMMA_ATHENA,
            addedManually = true,
        )
        if (!deviceRepository.addManual(device)) {
            return "This device is already in the list."
        }
        if (deviceRepository.devices.value.size == 1) {
            checkConnection()
        }
        return ""
    }

    fun removeDevice(dongleId: String) {
        val wasSelected = deviceRepository.selectedDongleId.value == dongleId
        deviceRepository.remove(dongleId)
        if (wasSelected) {
            state.value = state.value.copy(connection = ConnectionState.Unknown)
            checkConnection()
        }
    }

    // ---- Mapbox ----

    fun showMapboxDialog() {
        state.value = state.value.copy(mapboxDialogVisible = true, mapboxMessage = "")
    }

    fun hideMapboxDialog() {
        state.value = state.value.copy(mapboxDialogVisible = false, mapboxMessage = "")
    }

    /** Checks [rawToken] with Mapbox's Tokens API and stores it encrypted only when it is a valid public token. */
    fun saveMapboxToken(rawToken: String) {
        val setup = mapbox ?: return
        val token = rawToken.trim()
        if (token.isEmpty()) {
            state.value = state.value.copy(mapboxMessage = "Paste a token first.")
            return
        }
        if (MapboxTokenRules.isSecretToken(token)) {
            state.value = state.value.copy(mapboxMessage = "This is a secret token (sk.). Paste your Default public token (pk.) instead.")
            return
        }
        if (!MapboxTokenRules.isPublicToken(token)) {
            state.value = state.value.copy(mapboxMessage = "A Mapbox public token starts with pk. (Default public token on the Tokens page).")
            return
        }
        state.value = state.value.copy(mapboxBusy = true, mapboxMessage = "")
        viewModelScope.launch {
            val check = setup.verifier.verify(token)
            if (check is MapboxTokenCheck.Valid) {
                try {
                    withContext(ioDispatcher) { setup.tokenStore.save(token) }
                } catch (error: GeneralSecurityException) {
                    state.value = state.value.copy(mapboxBusy = false, mapboxMessage = "Token not saved. " + (error.message ?: "Keystore error"))
                    return@launch
                }
                state.value = state.value.copy(mapboxBusy = false, mapboxDialogVisible = false, hasMapboxToken = true, mapboxMapToken = token)
                // the selected car gets it right away; if it is off, with the next destination
                val device = deviceRepository.selectedDevice()
                if (device != null) {
                    sendMapboxToken(token, device)
                }
                refreshRoutes()
            } else if (check is MapboxTokenCheck.Rejected) {
                state.value = state.value.copy(mapboxBusy = false, mapboxMessage = "Token not saved: Mapbox answered ${check.code}.")
            } else if (check is MapboxTokenCheck.Failed) {
                state.value = state.value.copy(mapboxBusy = false, mapboxMessage = "Token not saved. " + TransportErrorText.describe(check.error))
            }
        }
    }

    /** Removes the token from this phone and from the selected car, which goes back to comma's route service. */
    fun removeMapboxToken() {
        mapbox?.tokenStore?.clear()
        routesJob?.cancel()
        state.value = state.value.copy(
            hasMapboxToken = false,
            mapboxMapToken = "",
            routes = emptyList(),
            routesLoading = false,
            routesMessage = "",
            locationPermissionNeeded = false,
        )
        val device = deviceRepository.selectedDevice() ?: return
        viewModelScope.launch {
            sendMapboxToken("", device)
        }
    }

    private suspend fun loadMapboxToken(): String? {
        val setup = mapbox ?: return null
        return withContext(ioDispatcher) { setup.tokenStore.load() }
    }

    /**
     * The car asks Mapbox for its routes with this token ("" removes it). Silent on purpose: a car that is off,
     * or runs software without setMapboxToken (unmodified openpilot), keeps routing as before, and the token goes
     * again with the next destination.
     */
    private suspend fun sendMapboxToken(token: String, device: PairedDevice) {
        transports.forDevice(device).setMapboxToken(device, token)
    }

    // ---- route preview ----

    /** Route previews from the phone's position to the destination through the stops. */
    fun refreshRoutes() {
        routesJob?.cancel()
        val planning = routePlanning
        val target = state.value.destination
        if (planning == null || target == null || !state.value.hasMapboxToken) {
            state.value = state.value.copy(routes = emptyList(), routesLoading = false, routesMessage = "", locationPermissionNeeded = false)
            return
        }
        if (!planning.location.hasPermission()) {
            state.value = state.value.copy(
                routes = emptyList(),
                routesLoading = false,
                routesMessage = LOCATION_NEEDED_MESSAGE,
                locationPermissionNeeded = true,
            )
            return
        }
        state.value = state.value.copy(routesLoading = true, routesMessage = "", locationPermissionNeeded = false)
        routesJob = viewModelScope.launch {
            val position = planning.location.currentLocation()
            state.value = state.value.copy(origin = position)
            if (position == null) {
                state.value = state.value.copy(
                    routes = emptyList(),
                    routesLoading = false,
                    routesMessage = "No position for this phone. Turn location on and try again.",
                )
                return@launch
            }

            val stopPoints = mutableListOf<LatLng>()
            for (stop in state.value.stops) {
                stopPoints.add(LatLng(stop.latitude, stop.longitude))
            }
            val result = planning.directions.routes(position, stopPoints, LatLng(target.latitude, target.longitude))
            if (result is TransportResult.Ok) {
                val found = result.value
                var selected = state.value.selectedRouteIndex
                if (selected >= found.size) {
                    selected = 0
                }
                var message = ""
                if (found.isEmpty()) {
                    message = "Mapbox found no route."
                }
                state.value = state.value.copy(routes = found, selectedRouteIndex = selected, routesLoading = false, routesMessage = message)
            } else {
                val error = (result as TransportResult.Failed).error
                var message = TransportErrorText.describe(error)
                if (error == TransportError.Unauthorized) {
                    message = "Mapbox rejected the token (HTTP 401). Check it in Devices."
                } else if (error is TransportError.DeviceRejected) {
                    message = "Mapbox: " + error.reason
                }
                state.value = state.value.copy(routes = emptyList(), selectedRouteIndex = 0, routesLoading = false, routesMessage = message)
            }
        }
    }

    /** Collected only while the map is visible in the foreground. */
    suspend fun trackMyLocation() {
        val location = routePlanning?.location ?: return
        try {
            location.locationUpdates().collectLatest { position ->
                state.update { it.copy(phonePosition = position, locationUnavailable = false) }
                delay(5_000)
                state.update { it.copy(phonePosition = null) }
            }
        } finally {
            state.update { it.copy(phonePosition = null) }
        }
    }

    /** Center once on the live fix, or give the location service a few seconds to get one. */
    fun recenterMyLocation() {
        if (state.value.locating || routePlanning?.location?.hasPermission() != true) return
        state.update { it.copy(locating = true, locationUnavailable = false) }
        viewModelScope.launch {
            val position = withTimeoutOrNull(10_000) { state.mapNotNull { it.phonePosition }.first() }
            state.update {
                it.copy(
                    locating = false,
                    locationUnavailable = position == null,
                    recenterRequest = if (position != null) it.recenterRequest + 1 else it.recenterRequest,
                )
            }
        }
    }

    /** The answer of the permission dialog the screen showed. */
    fun onLocationPermissionResult(granted: Boolean) {
        if (granted) {
            refreshRoutes()
            return
        }
        state.value = state.value.copy(locationPermissionNeeded = false, routesMessage = LOCATION_DENIED_MESSAGE)
    }

    fun selectRoute(index: Int) {
        if (index < 0 || index >= state.value.routes.size) {
            return
        }
        state.value = state.value.copy(selectedRouteIndex = index, feedback = null)
    }

    /** Adds a stop before the destination, in the order they are added. */
    fun addStop(latitude: Double, longitude: Double) {
        if (!CoordinateRules.isValid(latitude, longitude)) {
            return
        }
        if (state.value.destination == null || state.value.stops.size >= MAX_STOPS) {
            return
        }
        val stops = state.value.stops.toMutableList()
        stops.add(Destination(latitude = latitude, longitude = longitude, name = "Stop ${stops.size + 1}"))
        state.value = state.value.copy(stops = stops, selectedRouteIndex = 0, feedback = null)
        refreshRoutes()
    }

    fun removeStop(index: Int) {
        val current = state.value.stops
        if (index < 0 || index >= current.size) {
            return
        }
        val renamed = mutableListOf<Destination>()
        for (position in current.indices) {
            if (position == index) {
                continue
            }
            renamed.add(current[position].copy(name = "Stop ${renamed.size + 1}"))
        }
        state.value = state.value.copy(stops = renamed, selectedRouteIndex = 0, feedback = null)
        refreshRoutes()
    }

    // ---- points of interest ----

    /**
     * The places of [category] in [area], the part of the map the user sees (null until the map has reported it).
     * They stay on the map until hidden or replaced by another category.
     */
    fun showPlaces(category: PlaceCategory, area: MapArea?) {
        val source = places ?: return
        placesJob?.cancel()
        if (area == null) {
            hidePlaces()
            placesNotice("The map is not ready yet. Try again in a moment.")
            return
        }
        val limited = area.limitedTo(PLACES_MAX_HALF_METERS)
        parkingOsm = emptyList()
        state.value = state.value.copy(placesCategory = category, places = emptyList(), placesLoading = true, placesArea = area)
        placesJob = viewModelScope.launch {
            val osm = async {
                source.search(category, limited).also { early ->
                    if (early is TransportResult.Ok && state.value.places.isEmpty()) {
                        state.value = state.value.copy(places = early.value)
                    }
                }
            }
            val official = if (category == PlaceCategory.PARKING) parking?.placesIn(limited).orEmpty() else emptyList()
            if (official.isNotEmpty()) state.value = state.value.copy(places = official)
            val result = osm.await()
            if (result is TransportResult.Ok) {
                if (category == PlaceCategory.PARKING) parkingOsm = result.value
                val found = ParkingAvailability.merge(official, result.value)
                if (found.isEmpty()) {
                    noPlaces()
                    placesNotice(category.label + ": none in this part of the map.")
                    return@launch
                }
                state.value = state.value.copy(places = found, placesLoading = false)
            } else if (official.isNotEmpty()) {
                state.value = state.value.copy(placesLoading = false)
            } else {
                val error = (result as TransportResult.Failed).error
                noPlaces()
                placesNotice(OverpassPlaces.errorText(error))
            }
        }
    }

    fun hidePlaces() {
        placesJob?.cancel()
        noPlaces()
    }

    private fun noPlaces() {
        state.value = state.value.copy(placesCategory = null, places = emptyList(), placesLoading = false, placesArea = null)
    }

    /** A place tapped on the map becomes the destination; the places stay, to compare or add one as a stop. */
    fun choosePlace(place: Place) {
        resolveJob?.cancel()
        // what came with the place: no need to ask again
        val info = place.info
        if (info != null && place.osmId.isNotEmpty()) {
            state.value = state.value.copy(placeInfo = state.value.placeInfo + (place.osmId to info))
        }
        state.value = state.value.copy(
            destination = place.toDestination(),
            destinationSource = DestinationResolver.SOURCE_PLACES,
            choices = emptyList(),
            suggestions = emptyList(),
            resolving = false,
            resolveError = "",
            feedback = null,
        )
        destinationChanged()
    }

    private fun placesNotice(message: String) {
        state.value = state.value.copy(placesMessage = message, placesMessageRequest = state.value.placesMessageRequest + 1)
    }

    /** What the device gets besides the destination: the stops, or via points of the alternative picked on the map. */
    fun plannedWaypoints(): List<RouteWaypoint> {
        val current = state.value
        val waypoints = mutableListOf<RouteWaypoint>()
        for (stop in current.stops) {
            waypoints.add(RouteWaypoint(stop.latitude, stop.longitude, via = false))
        }
        if (waypoints.isEmpty() && current.selectedRouteIndex > 0 && current.selectedRouteIndex < current.routes.size) {
            return RouteShaping.viaPoints(current.routes[current.selectedRouteIndex])
        }
        return waypoints
    }

    /** A new destination starts a new plan. */
    private fun destinationChanged() {
        routesJob?.cancel()
        suggestJob?.cancel()
        state.value = state.value.copy(
            stops = emptyList(),
            selectedRouteIndex = 0,
            routes = emptyList(),
            routesLoading = false,
            routesMessage = "",
            locationPermissionNeeded = false,
        )
        val destination = state.value.destination
        if (destination != null) {
            refreshRoutes()
            lookUpInfo(listOf(destination))
        }
    }

    /** Opening hours, phone and website of [destinations] from OpenStreetMap, for those not known yet. */
    private fun lookUpInfo(destinations: List<Destination>) {
        val lookup = placeInfoLookup ?: return
        val known = state.value.placeInfo
        val missing = destinations.filter { destination -> destination.osmId.isNotEmpty() && !known.containsKey(destination.osmId) }
        if (missing.isEmpty()) {
            return
        }
        viewModelScope.launch {
            val found = lookup.lookup(missing)
            if (found.isNotEmpty()) {
                state.value = state.value.copy(placeInfo = state.value.placeInfo + found)
            }
        }
    }

    private suspend fun refreshTokenState() {
        var mapboxStored = false
        if (mapbox != null) {
            mapboxStored = mapbox.tokenStore.hasToken()
        }
        state.value = state.value.copy(hasMapboxToken = mapboxStored)
        if (mapboxStored && routePlanning != null) {
            // loaded first: state.value read before the suspension would overwrite what changed meanwhile
            val mapToken = loadMapboxToken() ?: ""
            state.value = state.value.copy(mapboxMapToken = mapToken)
        }
        val token = withContext(ioDispatcher) { tokenStore.load() }
        if (token == null) {
            state.value = state.value.copy(hasToken = false, tokenExpirySeconds = null)
            return
        }
        state.value = state.value.copy(hasToken = true, tokenExpirySeconds = JwtInfo.expirySeconds(token))
    }

    companion object {
        // sunnypilot setNavRoute accepts 20 waypoints; three are left for the via points of an alternative
        const val MAX_STOPS = 10

        // places are looked up at most this far from the middle of the map: 50 x 50 km
        private const val PLACES_MAX_HALF_METERS = 25_000.0

        // the suggestions wait for a pause in the typing, and need two letters: one gives anything
        private const val SUGGEST_DELAY_MILLIS = 300L
        private const val MIN_SUGGEST_LENGTH = 2
        private const val MAX_SUGGESTIONS = 6

        // a map showing more than about 140 x 140 km says nothing about where the user is
        private const val SEARCH_MAP_MAX_HALF_DIAGONAL_METERS = 100_000.0

        /** A name or an address to suggest places for: not coordinates or a map link, which need no suggestions. */
        fun isPlaceName(text: String): Boolean {
            if (text.length < MIN_SUGGEST_LENGTH) {
                return false
            }
            if (CoordinateParser.parse(text) != null) {
                return false
            }
            return ShareTextParser.parse(text, "").link.isEmpty()
        }

        private const val LOCATION_NEEDED_MESSAGE = "The route preview starts from this phone's position: allow location access."
        private const val LOCATION_DENIED_MESSAGE =
            "No location access: the route preview starts from this phone's position. Allow it in the app settings."

        fun factory(container: AppContainer): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val viewModel = MainViewModel(
                        resolver = container.destinationResolver,
                        placeSearch = container.placeSearch,
                        transports = container.transports,
                        commaTransport = container.commaTransport,
                        tokenStore = container.tokenStore,
                        favoritesRepository = container.favoritesRepository,
                        deviceRepository = container.deviceRepository,
                        ioDispatcher = container.ioDispatcher,
                        mapbox = container.mapbox,
                        routePlanning = container.routePlanning,
                        places = container.places,
                        suggestionSearch = container.nearbySearch,
                        placeInfoLookup = container.placeInfo,
                        parking = container.parking,
                        placeMedia = container.placeMedia,
                    )
                    return viewModel as T
                }
            }
        }
    }
}
