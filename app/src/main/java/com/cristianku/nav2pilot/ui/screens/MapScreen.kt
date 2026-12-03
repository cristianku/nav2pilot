package com.cristianku.nav2pilot.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.activity.compose.BackHandler
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.repeatOnLifecycle
import com.cristianku.nav2pilot.places.stateAt
import java.time.Instant
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cristianku.nav2pilot.R
import com.cristianku.nav2pilot.mapbox.RoutePreview
import com.cristianku.nav2pilot.mapbox.RouteShaping
import com.cristianku.nav2pilot.model.Destination
import com.cristianku.nav2pilot.model.LatLng
import com.cristianku.nav2pilot.model.PairedDevice
import com.cristianku.nav2pilot.places.MapArea
import com.cristianku.nav2pilot.places.Place
import com.cristianku.nav2pilot.places.PlaceCategory
import com.cristianku.nav2pilot.places.PlaceInfo
import com.cristianku.nav2pilot.places.PlaceMedia
import com.cristianku.nav2pilot.places.PlaceKinds
import com.cristianku.nav2pilot.ui.ConnectionState
import com.cristianku.nav2pilot.ui.Formatting
import com.cristianku.nav2pilot.ui.MainUiState
import com.cristianku.nav2pilot.ui.MainViewModel
import com.cristianku.nav2pilot.ui.MapIntents
import com.cristianku.nav2pilot.ui.SendFeedback
import com.cristianku.nav2pilot.ui.components.readClipboardText
import com.cristianku.nav2pilot.ui.map.MapColors
import com.cristianku.nav2pilot.ui.map.MapInsets
import com.cristianku.nav2pilot.ui.map.NavMap
import com.cristianku.nav2pilot.ui.map.STOP_COLOR
import com.cristianku.nav2pilot.ui.map.placeSymbol
import com.cristianku.nav2pilot.ui.theme.StatusColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.util.Locale

/** What the map screen does, wired to the view model by the root. */
class MapActions(
    val onSearch: (String) -> Unit,
    /** The text in the search field changed: suggestions follow. */
    val onTypeSearch: (String) -> Unit,
    val onVoiceSearch: (String) -> Unit,
    val onChooseCandidate: (Destination) -> Unit,
    val onDismissChoices: () -> Unit,
    val onClearSelection: () -> Unit,
    val onToggleFavorite: () -> Unit,
    val isPlaceFavorite: (Destination) -> Boolean,
    val onTogglePlaceFavorite: (Destination) -> Unit,
    val onSelectDevice: (String) -> Unit,
    val onCheckConnection: () -> Unit,
    val onSend: () -> Unit,
    val onClearOnDevice: () -> Unit,
    val onPickOnMap: (Double, Double) -> Unit,
    val onAddStop: (Double, Double) -> Unit,
    val onRemoveStop: (Int) -> Unit,
    val onSelectRoute: (Int) -> Unit,
    val onRefreshRoutes: () -> Unit,
    val onRefreshMyLocation: (Boolean) -> Unit,
    val onLocationPermissionResult: (Boolean) -> Unit,
    val onShowMapboxDialog: () -> Unit,
    val onSaveMapboxToken: (String) -> Unit,
    val onHideMapboxDialog: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onConnect: () -> Unit,
    val onOpenFavorites: () -> Unit,
    /** The area is the part of the map in view, null before the map has reported it. */
    val onShowPlaces: (PlaceCategory, MapArea?) -> Unit,
    val onHidePlaces: () -> Unit,
    val onChoosePlace: (Place) -> Unit,
    val refreshParking: suspend (MapArea) -> Unit,
    val previewInfo: suspend (Place) -> PlaceInfo?,
    val placeMedia: PlaceMedia?,
    val shortcuts: Map<String, Destination>,
    val recent: List<Destination>,
    val setShortcut: (String, Destination?) -> Unit,
    val clearRecent: () -> Unit,
    val onMapAreaChange: (MapArea) -> Unit,
)

/**
 * The only screen: the map fills it. Search, car, settings, points of interest and favorites float on top; the
 * destination panel comes up from the bottom (phone) or sits in a column on the left (landscape: the driver's side
 * in left-hand-drive cars) once there is a destination.
 */
@Composable
fun MapScreen(
    state: MainUiState,
    devices: List<PairedDevice>,
    selectedDevice: PairedDevice?,
    isFavorite: Boolean,
    wide: Boolean,
    mapVisible: Boolean,
    actions: MapActions,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val focusManager = LocalFocusManager.current
    val darkTheme = isSystemInDarkTheme()

    // the search pill: always there without a destination; with one, a tap on the map shows or hides it
    var searchShown by rememberSaveable { mutableStateOf(false) }
    var searchEditing by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var seenVoice by rememberSaveable { mutableIntStateOf(0) }
    var zoomSteps by remember { mutableIntStateOf(0) }
    var panelSizePx by remember { mutableIntStateOf(0) }
    var previewSizePx by remember { mutableIntStateOf(0) }
    // read only when a category is picked, so a moving map does not recompose the screen
    var mapArea by remember { mutableStateOf<MapArea?>(null) }
    // a place tapped while there is a destination: as a stop, or instead of it
    var tappedPlace by remember(state.placesCategory, state.showSendTabRequest) { mutableStateOf<Place?>(null) }
    var parkingNow by remember { mutableStateOf(Instant.now()) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(state.placesCategory, state.placesArea, state.placesLoading, lifecycle, mapVisible) {
        parkingNow = Instant.now()
        val area = state.placesArea
        if (mapVisible && state.placesCategory == PlaceCategory.PARKING && area != null && !state.placesLoading) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    parkingNow = Instant.now()
                    actions.refreshParking(area)
                    delay(60_000)
                }
            }
        }
    }
    BackHandler(tappedPlace != null) { tappedPlace = null }
    // the panel keeps showing the destination while it slides away
    var lastDestination by remember { mutableStateOf(state.destination) }
    if (state.destination != null) {
        lastDestination = state.destination
    }
    val haptics = LocalHapticFeedback.current
    // "none found" and the errors of the places, shown for a few seconds under the chips
    var placesNotice by remember { mutableStateOf("") }

    val hasDestination = state.destination != null
    val searchVisible = !hasDestination || searchShown || searchEditing

    // a new destination closes the search
    LaunchedEffect(state.destination) {
        if (state.destination != null) {
            searchEditing = false
            searchShown = false
            focusManager.clearFocus()
        }
    }
    LaunchedEffect(state.voiceRequest) {
        if (state.voiceRequest != seenVoice) {
            seenVoice = state.voiceRequest
            tappedPlace = null
            searchQuery = state.voiceQuery
            searchEditing = true
        }
    }

    val requestLocation = locationPermission(state = state, actions = actions)

    val statusBarPx = WindowInsets.statusBars.getTop(density)
    val navigationBarPx = WindowInsets.navigationBars.getBottom(density)
    // side system bars: the Carlinkit dock on the left, the 3-button bar of a phone in landscape
    val sideBarLeftPx = WindowInsets.safeDrawing.getLeft(density, layoutDirection)
    val sideBarRightPx = WindowInsets.safeDrawing.getRight(density, layoutDirection)
    // a second row under the search: the kinds of places
    var topBarHeight = TOP_BAR_HEIGHT
    if (!searchEditing) {
        topBarHeight = TOP_BAR_HEIGHT + CHIPS_ROW_HEIGHT
    }
    val topBarPx = with(density) { topBarHeight.roundToPx() }
    // favorites, the car and the recentre button along the bottom, without a destination
    val bottomRowPx = with(density) { BOTTOM_ROW_HEIGHT.roundToPx() }
    val insets: MapInsets
    if (tappedPlace != null && !wide) {
        insets = MapInsets(left = sideBarLeftPx, top = statusBarPx + topBarPx,
            right = sideBarRightPx, bottom = navigationBarPx + previewSizePx)
    } else if (wide && hasDestination) {
        insets = MapInsets(
            left = sideBarLeftPx + panelSizePx,
            top = statusBarPx + topBarPx,
            right = sideBarRightPx,
            bottom = navigationBarPx,
        )
    } else if (hasDestination) {
        insets = MapInsets(
            left = sideBarLeftPx,
            top = statusBarPx + topBarPx,
            right = sideBarRightPx,
            bottom = panelSizePx,
        )
    } else {
        insets = MapInsets(
            left = sideBarLeftPx,
            top = statusBarPx + topBarPx,
            right = sideBarRightPx,
            bottom = navigationBarPx + bottomRowPx,
        )
    }

    // the map shows much that the places on it were not looked up in: offer to look again
    val movedSincePlaces by remember(state.placesArea) {
        derivedStateOf {
            val searched = state.placesArea
            val shown = mapArea
            searched != null && shown != null && shown.movedFrom(searched)
        }
    }

    val mapColors = MapColors(
        selectedRoute = MaterialTheme.colorScheme.primary.toArgb(),
        otherRoute = UNPICKED_ROUTE_COLOR,
        myLocation = MY_LOCATION_COLOR,
    )

    Box(modifier = Modifier.fillMaxSize()) {
        NavMap(
            state = state,
            zoomSteps = zoomSteps,
            preview = tappedPlace,
            parkingNow = parkingNow,
            darkTheme = darkTheme,
            insets = insets,
            colors = mapColors,
            onTap = {
                if (tappedPlace != null) {
                    tappedPlace = null
                } else if (searchEditing) {
                    searchEditing = false
                    focusManager.clearFocus()
                    actions.onDismissChoices()
                } else if (hasDestination) {
                    searchShown = !searchShown
                }
            },
            onLongPress = { latitude, longitude ->
                if (tappedPlace == null) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (state.destination == null) actions.onPickOnMap(latitude, longitude)
                    else actions.onAddStop(latitude, longitude)
                }
            },
            onSelectRoute = { index ->
                if (tappedPlace == null) actions.onSelectRoute(index) else tappedPlace = null
            },
            onTapPlace = { index ->
                state.places.getOrNull(index)?.let { place ->
                    searchEditing = false
                    focusManager.clearFocus()
                    tappedPlace = place
                }
            },
            onAreaChange = { area ->
                mapArea = area
                actions.onMapAreaChange(area)
            },
            modifier = Modifier.fillMaxSize(),
        )

        // the controls stay clear of side system bars (the Carlinkit dock sits on the left); the map goes under them
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        ) {
            // the column in landscape takes a share of the width left by the side bars, within limits
            var widePanelWidth = maxWidth * WIDE_PANEL_FRACTION
            if (widePanelWidth < WIDE_PANEL_MIN_WIDTH) {
                widePanelWidth = WIDE_PANEL_MIN_WIDTH
            }
            if (widePanelWidth > WIDE_PANEL_MAX_WIDTH) {
                widePanelWidth = WIDE_PANEL_MAX_WIDTH
            }

            // the destination panel: a column on the left in landscape, a sheet at the bottom on a phone
            val destination = lastDestination
            if (wide) {
                AnimatedVisibility(
                    visible = hasDestination && tappedPlace == null,
                    enter = slideInHorizontally { width -> -width } + fadeIn(),
                    exit = slideOutHorizontally { width -> -width } + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .width(widePanelWidth),
                ) {
                    if (destination != null) {
                        Box(modifier = Modifier.onSizeChanged { size -> panelSizePx = size.width }) {
                            DestinationPanel(
                                state = state,
                                destination = destination,
                                devices = devices,
                                selectedDevice = selectedDevice,
                                isFavorite = isFavorite,
                                wide = true,
                                actions = actions,
                            )
                        }
                    }
                }
            } else {
                AnimatedVisibility(
                    visible = hasDestination && tappedPlace == null,
                    enter = slideInVertically { height -> height } + fadeIn(),
                    exit = slideOutVertically { height -> height } + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                ) {
                    if (destination != null) {
                        Box(modifier = Modifier.onSizeChanged { size -> panelSizePx = size.height }) {
                            DestinationPanel(
                                state = state,
                                destination = destination,
                                devices = devices,
                                selectedDevice = selectedDevice,
                                isFavorite = isFavorite,
                                wide = false,
                                actions = actions,
                            )
                        }
                    }
                }
            }

            // top: the search and the settings (the car in the search's place when it is hidden), under them the
            // kinds of places to show on the map
            var topRowStart = 0.dp
            if (wide && hasDestination) {
                topRowStart = widePanelWidth
            }
            val carButton: @Composable () -> Unit = {
                CarButton(
                    devices = devices,
                    selectedDevice = selectedDevice,
                    connection = state.connection,
                    hasToken = state.hasToken,
                    sending = state.sending,
                    actions = actions,
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = topRowStart, top = 8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.padding(horizontal = 12.dp),
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchVisible) {
                            SearchBox(
                                state = state,
                                editing = searchEditing,
                                query = searchQuery,
                                setQuery = { searchQuery = it },
                                onStartEditing = { tappedPlace = null; searchQuery = ""; searchEditing = true },
                                onStopEditing = {
                                    searchEditing = false
                                    focusManager.clearFocus()
                                    actions.onDismissChoices()
                                },
                                actions = actions,
                            )
                        } else if (selectedDevice != null) {
                            carButton()
                        }
                    }
                    // while typing the search gets the whole row, as in Google Maps
                    if (!searchEditing) {
                        Spacer(Modifier.width(8.dp))
                        MapButton(
                            painter = rememberVectorPainter(Icons.Filled.Settings),
                            description = "Settings",
                            onClick = actions.onOpenSettings,
                        )
                    }
                }
                if (!searchEditing) {
                    val showCategory: (PlaceCategory) -> Unit = { category ->
                        tappedPlace = null
                        actions.onShowPlaces(category, mapArea)
                    }
                    Row(Modifier.fillMaxWidth().padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            PlaceChips(
                                category = state.placesCategory,
                                loading = state.placesLoading,
                                onShow = showCategory,
                                onHide = actions.onHidePlaces,
                            )
                        }
                        PlacesMenuButton(state.placesCategory, showCategory, actions.onHidePlaces)
                    }
                    val shownCategory = state.placesCategory
                    AnimatedVisibility(
                        visible = shownCategory != null && !state.placesLoading && movedSincePlaces,
                        enter = fadeIn() + scaleIn(initialScale = 0.9f),
                        exit = fadeOut() + scaleOut(targetScale = 0.9f),
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        SearchAreaButton(
                            onClick = {
                                 if (shownCategory != null) {
                                    tappedPlace = null
                                     actions.onShowPlaces(shownCategory, mapArea)
                                }
                            },
                        )
                    }
                    AnimatedVisibility(
                        visible = placesNotice.isNotEmpty(),
                        enter = fadeIn() + slideInVertically { height -> -height / 2 },
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        MapNotice(text = placesNotice)
                    }
                }
            }

            // Keep the zoom buttons above the GPS button, without using space in the bottom row.
            // These controls are hidden with a destination or while typing.
            val stackedZoomHeight = with(density) { (statusBarPx + navigationBarPx).toDp() } +
                topBarHeight + BOTTOM_ROW_HEIGHT + (MAP_BUTTON_SIZE + ZOOM_BUTTON_GAP) * 2
            val stackedZoom = maxHeight >= stackedZoomHeight
            AnimatedVisibility(
                visible = !hasDestination && !searchEditing && tappedPlace == null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(start = 12.dp, end = 12.dp, bottom = 16.dp),
                ) {
                    MapZoomButtons(
                        stacked = stackedZoom,
                        onZoom = { zoomSteps += it },
                        modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = MAP_BUTTON_SIZE + ZOOM_BUTTON_GAP),
                    )
                    Row(
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MapButton(
                            painter = rememberVectorPainter(Icons.Filled.Favorite),
                            description = "Favorites",
                            onClick = actions.onOpenFavorites,
                        )
                        Box(
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            carButton()
                        }
                        MapButton(
                            painter = painterResource(R.drawable.ic_my_location),
                            description = "Show my position",
                            onClick = {
                                if (hasLocationPermission(context)) {
                                    actions.onRefreshMyLocation(true)
                                } else {
                                    requestLocation()
                                }
                            },
                        )
                    }
                }
            }
            tappedPlace?.let { place ->
                val same = state.destination?.sameLocationAs(place.toDestination()) == true
                // The selected pin stays open across refreshes, but its previous count does not.
                val id = place.parkingReading?.id
                val current = when {
                    id != null -> state.places.firstOrNull { it.parkingReading?.id == id } ?: place.copy(parkingReading = null)
                    place.category == PlaceCategory.PARKING && place.osmId.isNotEmpty() ->
                        state.places.firstOrNull { it.osmId == place.osmId } ?: place
                    else -> place
                }
                key(place.osmId, place.latitude, place.longitude, place.name) {
                    PlacePreview(
                        current, parkingNow, canGo = !same,
                        saved = actions.isPlaceFavorite(current.toDestination()),
                        previewInfo = actions.previewInfo, media = actions.placeMedia,
                        compactLimit = maxHeight * 0.65f, expandedHeight = maxHeight * 0.85f,
                        onToggleFavorite = { actions.onTogglePlaceFavorite(current.toDestination()) },
                        canAddStop = !same && hasDestination && state.stops.size < MainViewModel.MAX_STOPS,
                        onAddStop = { tappedPlace = null; actions.onAddStop(place.latitude, place.longitude) },
                        onGoHere = { tappedPlace = null; actions.onChoosePlace(current) },
                        onDismiss = { tappedPlace = null },
                        modifier = Modifier.align(if (wide) Alignment.BottomStart else Alignment.BottomCenter)
                            .navigationBarsPadding().padding(8.dp)
                            .onSizeChanged { previewSizePx = it.height }
                            .widthIn(max = if (wide) widePanelWidth else 520.dp),
                    )
                }
            }
        }
    }

    // "none found" and the errors of the places menu, once each (not again when the screen rotates)
    var placesMessageShown by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(state.placesMessageRequest) {
        if (state.placesMessageRequest != placesMessageShown) {
            placesMessageShown = state.placesMessageRequest
            placesNotice = state.placesMessage
            delay(NOTICE_MILLIS)
            placesNotice = ""
        }
    }

    // the panel and the settings offer the Mapbox setup
    if (state.mapboxDialogVisible) {
        MapboxTokenDialog(
            busy = state.mapboxBusy,
            message = state.mapboxMessage,
            onSave = actions.onSaveMapboxToken,
            onDismiss = actions.onHideMapboxDialog,
        )
    }
}

/**
 * The location permission: asked once at start (the map opens on the phone's position, as in Google Maps) and
 * when the route preview needs it; then the position is read again whenever the app comes back.
 * Returns what the recentre button calls without the permission: the dialog again, or the app settings once
 * Android no longer shows it.
 */
@Composable
private fun locationPermission(state: MainUiState, actions: MapActions): () -> Unit {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var asked by rememberSaveable { mutableStateOf(false) }
    var fromButton by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        var granted = false
        for (value in result.values) {
            if (value) {
                granted = true
            }
        }
        if (granted) {
            actions.onRefreshMyLocation(true)
        } else if (fromButton) {
            // "don't ask again": Android answers at once without a dialog, only the settings can change it
            openAppSettings(context)
        }
        fromButton = false
        actions.onLocationPermissionResult(granted)
    }
    val permissions = arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)

    LaunchedEffect(Unit) {
        if (hasLocationPermission(context)) {
            actions.onRefreshMyLocation(false)
        } else if (!asked) {
            asked = true
            launcher.launch(permissions)
        }
    }
    LaunchedEffect(state.locationPermissionNeeded) {
        if (state.locationPermissionNeeded && !asked) {
            asked = true
            launcher.launch(permissions)
        }
    }

    // back from the app settings, or from another app: the position may have changed
    val currentActions by rememberUpdatedState(actions)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && hasLocationPermission(context)) {
                currentActions.onRefreshMyLocation(false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    return {
        fromButton = true
        launcher.launch(permissions)
    }
}

/**
 * Round floating button on the map, at least 48 dp for use in the car. [active]: filled while what it shows is on
 * the map; [busy]: a spinner in place of the icon.
 */
@Composable
private fun MapButton(
    painter: Painter,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    busy: Boolean = false,
) {
    var background = MaterialTheme.colorScheme.surface
    var foreground = MaterialTheme.colorScheme.primary
    if (active) {
        background = MaterialTheme.colorScheme.primary
        foreground = MaterialTheme.colorScheme.onPrimary
    }
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = background,
        contentColor = foreground,
        shadowElevation = 6.dp,
        modifier = modifier.size(MAP_BUTTON_SIZE),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = foreground)
            } else {
                Icon(painter, contentDescription = description, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
private fun MapZoomButtons(stacked: Boolean, onZoom: (Int) -> Unit, modifier: Modifier = Modifier) {
    val zoomIn: @Composable () -> Unit = {
        MapButton(rememberVectorPainter(Icons.Filled.Add), stringResource(R.string.map_zoom_in), { onZoom(1) })
    }
    val zoomOut: @Composable () -> Unit = {
        MapButton(painterResource(R.drawable.ic_remove), stringResource(R.string.map_zoom_out), { onZoom(-1) })
    }
    if (stacked) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(ZOOM_BUTTON_GAP)) {
            zoomIn()
            zoomOut()
        }
    } else {
        // Keep both buttons above GPS on short car displays without covering the places menu.
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(ZOOM_BUTTON_GAP)) {
            zoomIn()
            zoomOut()
        }
    }
}

/** The POI icon always opens the full list, including the category selected in the chip row. */
@Composable
private fun PlacesMenuButton(category: PlaceCategory?, onShow: (PlaceCategory) -> Unit, onHide: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        MapButton(
            painter = painterResource(R.drawable.ic_places),
            description = stringResource(R.string.places_menu),
            onClick = { expanded = true },
            active = category != null,
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            for (entry in PlaceCategory.entries) {
                DropdownMenuItem(
                    text = { Text(categoryLabel(entry)) },
                    leadingIcon = { Icon(painterResource(placeSymbol(entry)), contentDescription = null) },
                    trailingIcon = if (entry == category) {
                        { Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.places_shown)) }
                    } else null,
                    onClick = { expanded = false; onShow(entry) },
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(R.string.places_hide)) },
                enabled = category != null,
                onClick = { expanded = false; onHide() },
            )
        }
    }
}

@Composable
private fun categoryLabel(entry: PlaceCategory): String = stringResource(when (entry) {
    PlaceCategory.FUEL -> R.string.places_fuel
    PlaceCategory.CHARGING -> R.string.places_charging
    PlaceCategory.PARKING -> R.string.places_parking
    PlaceCategory.REST_AREA -> R.string.places_rest_area
    PlaceCategory.RESTAURANT -> R.string.places_restaurant
    PlaceCategory.CAFE -> R.string.places_cafe
    PlaceCategory.SUPERMARKET -> R.string.places_supermarket
    PlaceCategory.HOTEL -> R.string.places_hotel
    PlaceCategory.PHARMACY -> R.string.places_pharmacy
})

/**
 * The kinds of places in a row that scrolls sideways; the one tapped is looked up in the part of the map in
 * view and drawn there, a second tap hides it.
 */
@Composable
private fun PlaceChips(
    category: PlaceCategory?,
    loading: Boolean,
    onShow: (PlaceCategory) -> Unit,
    onHide: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            // inside the scrolling row, so that the shadows are not cut
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (entry in PlaceCategory.entries) {
            val selected = entry == category
            PlaceChip(
                entry = entry,
                selected = selected,
                busy = selected && loading,
                onClick = {
                    if (selected) {
                        onHide()
                    } else {
                        onShow(entry)
                    }
                },
            )
        }
    }
}

@Composable
private fun PlaceChip(entry: PlaceCategory, selected: Boolean, busy: Boolean, onClick: () -> Unit) {
    var targetBackground = MaterialTheme.colorScheme.surface
    var targetForeground = MaterialTheme.colorScheme.onSurface
    var targetIcon = MaterialTheme.colorScheme.primary
    if (selected) {
        targetBackground = MaterialTheme.colorScheme.primary
        targetForeground = MaterialTheme.colorScheme.onPrimary
        targetIcon = MaterialTheme.colorScheme.onPrimary
    }
    val background by animateColorAsState(targetBackground, label = "chip background")
    val foreground by animateColorAsState(targetForeground, label = "chip text")
    val iconTint by animateColorAsState(targetIcon, label = "chip icon")
    Surface(
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = background,
        contentColor = foreground,
        shadowElevation = 3.dp,
        modifier = Modifier.height(CHIP_HEIGHT),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = iconTint)
            } else {
                Icon(painterResource(placeSymbol(entry)), contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(categoryLabel(entry), style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

/** Shown once the map has moved away from where the places on it were looked up. */
@Composable
private fun SearchAreaButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.primary,
        shadowElevation = 4.dp,
        modifier = Modifier
            .padding(top = 2.dp, bottom = 6.dp)
            .height(CHIP_HEIGHT),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Search this area", style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

/** A short message over the map, in the app's own look; screen readers read it out when it appears. */
@Composable
private fun MapNotice(text: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        shadowElevation = 4.dp,
        modifier = Modifier
            .padding(horizontal = 24.dp, vertical = 4.dp)
            .widthIn(max = NOTICE_MAX_WIDTH)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}

/** Non-modal: another pin can replace this preview without touching the current itinerary. */
@Composable
private fun PlacePreview(
    place: Place,
    now: Instant,
    canGo: Boolean,
    saved: Boolean,
    previewInfo: suspend (Place) -> PlaceInfo?,
    media: PlaceMedia?,
    compactLimit: Dp,
    expandedHeight: Dp,
    onToggleFavorite: () -> Unit,
    canAddStop: Boolean,
    onAddStop: () -> Unit,
    onGoHere: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier,
) {
    val garage = place.parkingReading
    val isRestaurant = place.category == PlaceCategory.RESTAURANT
    var expanded by rememberSaveable { mutableStateOf(false) }
    var compact by remember(compactLimit) { mutableStateOf(0.dp) }
    var dragged by remember { mutableStateOf<Dp?>(null) }
    val density = LocalDensity.current
    val dragState = rememberDraggableState { dy ->
        val base = dragged ?: if (expanded) expandedHeight else compact
        dragged = (base - with(density) { dy.toDp() }).coerceIn(compact.coerceAtMost(expandedHeight), expandedHeight)
    }
    BackHandler(expanded) { expanded = false }
    var contacts by remember(place.osmId, place.info) { mutableStateOf(place.info) }
    LaunchedEffect(place.osmId, isRestaurant, expanded) {
        if ((isRestaurant || expanded) && contacts == null && place.osmId.isNotEmpty()) contacts = previewInfo(place)
    }
    val sheetSize = dragged?.let { Modifier.height(it) } ?: if (expanded) Modifier.height(expandedHeight) else Modifier.heightIn(max = compactLimit)
    Surface(modifier = modifier.fillMaxWidth().then(sheetSize).onSizeChanged {
        if (!expanded && dragged == null) compact = with(density) { it.height.toDp() }.coerceAtMost(compactLimit)
    }, shape = RoundedCornerShape(20.dp), shadowElevation = 8.dp) {
        Column {
            val handle = stringResource(if (expanded) R.string.place_collapse else R.string.place_expand)
            Box(Modifier.fillMaxWidth().height(48.dp)
                .draggable(dragState, Orientation.Vertical, onDragStopped = { velocity ->
                    dragged?.let { height ->
                        val fling = with(density) { 264.dp.toPx() }
                        expanded = when {
                            velocity < -fling -> true
                            velocity > fling -> false
                            expanded -> expandedHeight - height < 22.dp
                            else -> height - compact >= 22.dp
                        }
                    }
                    dragged = null
                })
                .clickable(role = Role.Button, onClickLabel = handle) { expanded = !expanded }
                .semantics { contentDescription = handle }, contentAlignment = Alignment.Center) {
                Spacer(Modifier.size(44.dp, 5.dp).background(MaterialTheme.colorScheme.outline, CircleShape))
            }
            PlaceCardBody(place, garage, contacts, now, isRestaurant, saved, onToggleFavorite, onDismiss, canGo, onGoHere, canAddStop, onAddStop) {
                if (expanded) {
                    HorizontalDivider()
                    ExpandedPlaceDetails(place, contacts, media)
                }
            }
        }
    }
}

@Composable
private fun PlaceCardBody(place: Place, garage: com.cristianku.nav2pilot.places.ParkingReading?, contacts: PlaceInfo?,
                          now: Instant, isRestaurant: Boolean, saved: Boolean, onToggleFavorite: () -> Unit, onDismiss: () -> Unit,
                          canGo: Boolean, onGoHere: () -> Unit, canAddStop: Boolean, onAddStop: () -> Unit,
                          extra: @Composable () -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val title = garage?.title ?: if (place.name == place.category.singular && place.details.isNotBlank())
                    "${place.name} · ${place.details.substringBefore(',')}" else place.name
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onToggleFavorite) {
                    Icon(if (saved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        stringResource(if (saved) R.string.favorite_remove else R.string.favorite_add),
                        tint = if (saved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, "Close place preview") }
            }
            Text(garage?.address?.takeIf { it.isNotBlank() } ?: place.details.ifBlank { place.toDestination().coordinatesText() })
            val kind = PlaceKinds.label(place.kind).ifBlank { place.category.singular }
            Text(kindAndStatus(kind, contacts?.openingHours.orEmpty(), currentMinute()))
            if (isRestaurant && contacts != null) RestaurantActions(requireNotNull(contacts))
            if (place.parkingNotes.isNotEmpty()) Text(place.parkingNotes)
            if (place.category == PlaceCategory.PARKING) {
                val reading = garage?.takeIf { it.isFresh(now) }
                val total = garage?.total?.takeIf { it > 0 } ?: place.parkingCapacity
                ParkingStatusLabel(garage.stateAt(now))
                if (total != null) Text(stringResource(R.string.parking_total, total))
                if (garage != null) {
                    val time = java.time.format.DateTimeFormatter.ofPattern("HH:mm z").withZone(java.time.ZoneId.of(garage.zone))
                    Text(if (reading == null) garage.source else "${garage.source} · ${time.format(reading.published)}",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (canGo) Button(onClick = onGoHere) { Text("Go here") }
                if (canAddStop) TextButton(onClick = onAddStop) { Text("Add as stop") }
            }
            extra()
    }
}

/** The pill "Where to?"; tapped, it becomes the search field with the results under it. */
@Composable
private fun SearchBox(
    state: MainUiState,
    editing: Boolean,
    query: String,
    setQuery: (String) -> Unit,
    onStartEditing: () -> Unit,
    onStopEditing: () -> Unit,
    actions: MapActions,
) {
    val context = LocalContext.current
    val speech = remember {
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            .putExtra(RecognizerIntent.EXTRA_PROMPT, "Where to?")
    }
    val canDictate = remember(context) { speech.resolveActivity(context.packageManager) != null }
    val dictate = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull { it.isNotBlank() }?.let(actions.onVoiceSearch)
        }
    }
    val mic: @Composable () -> Unit = {
        if (canDictate) {
            IconButton(onClick = { dictate.launch(speech) }) {
                Icon(painterResource(R.drawable.ic_mic), contentDescription = "Dictate a destination")
            }
        }
    }
    if (!editing) {
        Surface(
            onClick = onStartEditing,
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = SEARCH_MAX_WIDTH)
                .height(MAP_BUTTON_SIZE),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                var text = "Where to?"
                if (state.resolving) {
                    text = "Looking it up…"
                }
                Text(
                    text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                mic()
            }
        }
        return
    }

    val focusRequester = remember { FocusRequester() }
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = SEARCH_MAX_WIDTH),
    ) {
        Column {
            // at least the pill's height, but free to grow: the TextField needs 56 dp, more with a large system font
            Row(
                modifier = Modifier.heightIn(min = MAP_BUTTON_SIZE),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onStopEditing) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close search")
                }
                TextField(
                    value = query,
                    onValueChange = { text ->
                        setQuery(text)
                        actions.onTypeSearch(text)
                    },
                    placeholder = { Text("Search or paste a link", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (query.isNotBlank()) {
                                actions.onSearch(query)
                            }
                        },
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                )
                if (state.resolving) {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                } else if (query.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            setQuery("")
                            actions.onTypeSearch("")
                        },
                    ) {
                        Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                    }
                } else {
                    mic()
                }
            }

            if (query.isEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                var hint by remember { mutableStateOf("") }
                Row {
                    for (slot in listOf("Home", "Work")) {
                        val saved = actions.shortcuts[slot]
                        TextButton(onClick = {
                            if (saved != null) { onStopEditing(); actions.onChooseCandidate(saved) }
                            else hint = "Choose a destination, then open Details → Set as $slot."
                        }) { Text(if (saved == null) "Set $slot" else slot) }
                    }
                }
                if (hint.isNotEmpty()) Text(hint, Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.bodySmall)
                if (actions.recent.isNotEmpty()) {
                    Column(Modifier.heightIn(max = 150.dp).verticalScroll(rememberScrollState())) {
                        for (d in actions.recent) {
                            TextButton(onClick = { onStopEditing(); actions.onChooseCandidate(d) }) { Text(d.displayName()) }
                        }
                        TextButton(onClick = actions.clearRecent) { Text("Clear recently sent") }
                    }
                }
                TextButton(
                    onClick = {
                        scope.launch {
                            val clip = readClipboardText(clipboard)
                            if (clip != null && clip.isNotBlank()) {
                                setQuery(clip)
                                actions.onSearch(clip)
                            }
                        }
                    },
                    enabled = !state.resolving,
                    modifier = Modifier.padding(start = 8.dp),
                ) {
                    Text("Paste a map link or coordinates", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (!state.geocoderAvailable) {
                Text(
                    "Address search is unavailable on this phone. Coordinates and map links still work.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }

            if (state.resolveError.isNotEmpty()) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Filled.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(state.resolveError, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                }
            }

            if (state.choices.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    modifier = Modifier
                        .heightIn(max = RESULTS_MAX_HEIGHT)
                        .verticalScroll(rememberScrollState()),
                ) {
                    val now = currentMinute()
                    for (choice in state.choices) {
                        ChoiceRow(
                            choice = choice,
                            near = state.searchCenter,
                            info = state.placeInfo[choice.osmId],
                            now = now,
                            onChoose = { actions.onChooseCandidate(choice) },
                        )
                    }
                }
            } else if (state.suggestions.isNotEmpty() && query.isNotBlank() && !state.resolving) {
                // while typing: the places that match, the nearest first; the search key still searches
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    modifier = Modifier
                        .heightIn(max = RESULTS_MAX_HEIGHT)
                        .verticalScroll(rememberScrollState()),
                ) {
                    val now = currentMinute()
                    for (suggestion in state.suggestions) {
                        ChoiceRow(
                            choice = suggestion,
                            near = state.searchCenter,
                            info = state.placeInfo[suggestion.osmId],
                            now = now,
                            onChoose = { actions.onChooseCandidate(suggestion) },
                        )
                    }
                }
            }
        }
    }
}

/**
 * A search result: its kind and address, with [near] known its distance from there, and when OpenStreetMap
 * has its opening hours ([info]) whether it is open at [now].
 */
@Composable
private fun ChoiceRow(choice: Destination, near: LatLng?, info: PlaceInfo?, now: LocalDateTime, onChoose: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onChoose)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KindIcon(choice.kind)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val city = choice.locality.takeUnless { it.equals(choice.displayName(), true) }.orEmpty()
                Text(choice.displayName() + if (city.isEmpty()) "" else " · $city",
                    Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                if (near != null) Text(RouteFormatting.distance(RouteShaping.distanceMeters(near, LatLng(choice.latitude, choice.longitude))),
                    style = MaterialTheme.typography.labelMedium)
            }
            val parts = mutableListOf<String>()
            val label = PlaceKinds.label(choice.kind)
            // "Zürich", a city: the label says nothing the name does not
            if (label.isNotEmpty() && !label.equals(choice.name, ignoreCase = true)) {
                parts.add(label)
            }
            // the coordinates only when nothing else tells the places apart
            if (choice.details.isNotEmpty()) {
                parts.add(choice.details)
            } else if (choice.displayName() != choice.coordinatesText()) {
                parts.add(choice.coordinatesText())
            }
            if (parts.isNotEmpty()) {
                Text(
                    parts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (info != null && info.openingHours.isNotEmpty()) {
                val status = kindAndStatus("", info.openingHours, now)
                if (status.isNotEmpty()) {
                    Text(status, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** The selected car with its online dot; a tap opens the car menu. */
@Composable
private fun CarButton(
    devices: List<PairedDevice>,
    selectedDevice: PairedDevice?,
    connection: ConnectionState,
    hasToken: Boolean,
    sending: Boolean,
    actions: MapActions,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Box {
        Surface(
            onClick = {
                if (!hasToken || devices.isEmpty()) {
                    actions.onOpenSettings()
                } else {
                    menuExpanded = true
                }
            },
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 6.dp,
            modifier = Modifier.height(MAP_BUTTON_SIZE),
        ) {
            Row(
                modifier = Modifier.padding(start = 14.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box {
                    Icon(
                        painterResource(R.drawable.ic_car),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    if (selectedDevice != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(10.dp)
                                .background(MaterialTheme.colorScheme.surface, CircleShape)
                                .padding(2.dp)
                                .background(connectionColor(connection), CircleShape),
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                var label = "Add your car"
                if (selectedDevice != null) {
                    label = Formatting.carName(selectedDevice)
                }
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = CAR_LABEL_MAX_WIDTH),
                )
            }
        }
        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            for (device in devices) {
                var name = Formatting.carName(device)
                if (selectedDevice != null && device.dongleId == selectedDevice.dongleId) {
                    name = "✓ " + name
                }
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        menuExpanded = false
                        actions.onSelectDevice(device.dongleId)
                    },
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = {
                    Column {
                        Text("Check connection")
                        Text(
                            connectionText(connection),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                enabled = selectedDevice != null,
                onClick = {
                    menuExpanded = false
                    actions.onCheckConnection()
                },
            )
            DropdownMenuItem(
                text = { Text("Clear destination on the car") },
                enabled = selectedDevice != null && !sending,
                onClick = {
                    menuExpanded = false
                    actions.onClearOnDevice()
                },
            )
        }
    }
}

/** Destination, routes, stops and the send button. */
@Composable
private fun DestinationPanel(
    state: MainUiState,
    destination: Destination,
    devices: List<PairedDevice>,
    selectedDevice: PairedDevice?,
    isFavorite: Boolean,
    wide: Boolean,
    actions: MapActions,
) {
    val context = LocalContext.current
    var detailsVisible by rememberSaveable(destination.latitude, destination.longitude) { mutableStateOf(false) }
    val info = state.placeInfo[destination.osmId]
    val now = currentMinute()
    val haptics = LocalHapticFeedback.current

    // the answer of the car: felt, and for a moment the button itself says "Sent"
    var justSent by remember { mutableStateOf(false) }
    val feedback = state.feedback
    LaunchedEffect(feedback) {
        justSent = false
        if (feedback != null && System.currentTimeMillis() - feedback.timeMillis < SENT_MILLIS) {
            if (feedback.success) {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                justSent = true
                delay(SENT_MILLIS)
                justSent = false
            } else {
                haptics.performHapticFeedback(HapticFeedbackType.Reject)
            }
        }
    }

    var shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    var panelModifier = Modifier.fillMaxWidth()
    if (wide) {
        shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
        panelModifier = Modifier.fillMaxSize()
    }

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 12.dp,
        modifier = panelModifier,
    ) {
        var contentModifier = Modifier
            .padding(horizontal = 16.dp)
            .navigationBarsPadding()
        if (wide) {
            contentModifier = contentModifier
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
        } else {
            contentModifier = contentModifier
                .heightIn(max = PANEL_MAX_HEIGHT)
                .verticalScroll(rememberScrollState())
        }
        Column(
            modifier = contentModifier.padding(top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // name, favorite, close
            Row(verticalAlignment = Alignment.Top) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 6.dp),
                ) {
                    Text(
                        destination.displayName(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (destination.details.isNotEmpty()) {
                        Text(
                            destination.details,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    // "Furniture store · Open · Closes 20:00"; a tap shows the week, the phone and the website
                    var label = PlaceKinds.label(destination.kind)
                    if (label.equals(destination.name, ignoreCase = true)) {
                        label = ""
                    }
                    val line = kindAndStatus(label, info?.openingHours ?: "", now)
                    if (line.isNotEmpty()) {
                        var lineModifier = Modifier.padding(top = 2.dp)
                        if (info != null && !info.isEmpty()) {
                            lineModifier = Modifier
                                .clickable { detailsVisible = !detailsVisible }
                                .then(lineModifier)
                        }
                        Text(line, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = lineModifier)
                    }
                }
                IconButton(
                    onClick = {
                        if (isFavorite) {
                            haptics.performHapticFeedback(HapticFeedbackType.ToggleOff)
                        } else {
                            haptics.performHapticFeedback(HapticFeedbackType.ToggleOn)
                        }
                        actions.onToggleFavorite()
                    },
                ) {
                    if (isFavorite) {
                        Icon(Icons.Filled.Favorite, contentDescription = "Remove from favorites", tint = MaterialTheme.colorScheme.primary)
                    } else {
                        Icon(Icons.Filled.FavoriteBorder, contentDescription = "Add to favorites", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = actions.onClearSelection) {
                    Icon(Icons.Filled.Close, contentDescription = "Clear destination", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // needed to decide whether to send it, so never folded away
            if (info != null && PlaceKinds.category(destination.kind) == PlaceCategory.RESTAURANT) RestaurantActions(info)
            if (destination.approximate) {
                NoticeRow(
                    text = "Approximate: the link only had the map centre. Check the pin on the map.",
                    color = StatusColors.warning(),
                )
            }

            RoutesBlock(state = state, actions = actions)

            if (state.stops.isNotEmpty()) {
                StopsRow(stops = state.stops, onRemove = actions.onRemoveStop)
            }

            // without comma prime the car only gets a route through the user's Mapbox token
            val needsMapbox = selectedDevice != null && selectedDevice.needsMapboxForRoutes() && !state.hasMapboxToken
            if (needsMapbox) {
                MapboxNotice(onSetUp = actions.onShowMapboxDialog)
            }

            SendButton(
                state = state,
                devices = devices,
                selectedDevice = selectedDevice,
                destinationOnly = needsMapbox,
                justSent = justSent,
                actions = actions,
            )

            AnimatedVisibility(visible = feedback != null, enter = fadeIn() + scaleIn(initialScale = 0.92f), exit = fadeOut()) {
                if (feedback != null) {
                    FeedbackRow(feedback = feedback)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { MapIntents.showOnMap(context, destination) }) {
                    Text("Open in maps")
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { detailsVisible = !detailsVisible }) {
                    if (detailsVisible) {
                        Text("Hide details")
                        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    } else {
                        Text("Details")
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
            if (detailsVisible) {
                Row {
                    for (slot in listOf("Home", "Work")) {
                        val assigned = actions.shortcuts[slot]?.sameLocationAs(destination) == true
                        TextButton(onClick = { actions.setShortcut(slot, if (assigned) null else destination) }) {
                            Text(if (assigned) "Remove $slot" else "Set as $slot")
                        }
                    }
                }
                if (info != null && !info.isEmpty()) {
                    Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 6.dp)) {
                        PlaceInfoBlock(info = info, now = now)
                    }
                }
                Column(
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(destination.coordinatesText(), style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace)
                    if (state.destinationSource.isNotEmpty()) {
                        Text(
                            "From: " + state.destinationSource,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        "Long-press the map to add a stop. The car follows the route you pick.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** The routes as chips ("28 min · 26 km"), or why there are none. */
@Composable
private fun RoutesBlock(state: MainUiState, actions: MapActions) {
    val context = LocalContext.current
    if (state.routesLoading) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(12.dp))
            Text("Computing routes…", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    if (state.routesMessage.isNotEmpty()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                state.routesMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f),
            )
            if (!hasLocationPermission(context)) {
                TextButton(onClick = { openAppSettings(context) }) {
                    Text("Allow")
                }
            } else {
                TextButton(onClick = actions.onRefreshRoutes) {
                    Text("Retry")
                }
            }
        }
        return
    }
    if (state.routes.isEmpty()) {
        return
    }
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (index in state.routes.indices) {
            RouteChip(
                route = state.routes[index],
                index = index,
                selected = index == state.selectedRouteIndex,
                onSelect = { actions.onSelectRoute(index) },
            )
        }
    }
}

@Composable
private fun RouteChip(route: RoutePreview, index: Int, selected: Boolean, onSelect: () -> Unit) {
    var label = RouteFormatting.duration(route.durationSeconds) + " · " + RouteFormatting.distance(route.distanceMeters)
    if (index == 0) {
        label = "Fastest · $label"
    }
    FilterChip(
        selected = selected,
        onClick = onSelect,
        label = { Text(label, maxLines = 1) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = Modifier.height(40.dp),
    )
}

@Composable
private fun StopsRow(stops: List<Destination>, onRemove: (Int) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (index in stops.indices) {
            InputChip(
                selected = false,
                onClick = { onRemove(index) },
                label = { Text("Stop ${index + 1}") },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .background(Color(STOP_COLOR), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${index + 1}", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                trailingIcon = {
                    Icon(Icons.Filled.Close, contentDescription = "Remove stop ${index + 1}", modifier = Modifier.size(18.dp))
                },
            )
        }
    }
}

/** Shown only when the selected car has no comma prime and there is no Mapbox token. */
@Composable
private fun MapboxNotice(onSetUp: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, top = 12.dp, end = 8.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    "No comma prime and no Mapbox token: your car will stay on \"Waiting for route\". " +
                        "A free Mapbox account fixes it.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            TextButton(onClick = onSetUp, modifier = Modifier.padding(start = 20.dp)) {
                Text("Set up Mapbox")
            }
        }
    }
}

/** The big button; without a car it leads to the settings instead. */
@Composable
private fun SendButton(
    state: MainUiState,
    devices: List<PairedDevice>,
    selectedDevice: PairedDevice?,
    destinationOnly: Boolean,
    justSent: Boolean,
    actions: MapActions,
) {
    if (!state.hasToken || devices.isEmpty() || selectedDevice == null) {
        var text = "Connect your car to send"
        if (state.hasToken) {
            text = "Choose your car"
        }
        Button(
            onClick = if (state.hasToken) actions.onOpenSettings else actions.onConnect,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SEND_BUTTON_HEIGHT),
        ) {
            // on two lines in the narrow landscape panel: centred like the one-line labels
            Text(text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        }
        return
    }

    // green for the moment it says "Sent"
    var targetColor = MaterialTheme.colorScheme.primary
    var contentColor = MaterialTheme.colorScheme.onPrimary
    if (justSent) {
        targetColor = StatusColors.sentButton()
        contentColor = Color.White
    }
    val buttonColor by animateColorAsState(targetColor, label = "send button")
    Button(
        onClick = actions.onSend,
        enabled = !state.sending,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = buttonColor, contentColor = contentColor),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = SEND_BUTTON_HEIGHT),
    ) {
        if (state.sending) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = contentColor,
            )
        } else if (justSent) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(22.dp))
        } else {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            var label = "Send to " + Formatting.carName(selectedDevice)
            if (justSent) {
                label = "Sent to " + Formatting.carName(selectedDevice)
            }
            Text(
                label,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (destinationOnly) {
                Text("destination only, no route", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun FeedbackRow(feedback: SendFeedback) {
    val color: Color
    if (feedback.success) {
        color = StatusColors.success()
    } else {
        color = MaterialTheme.colorScheme.error
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (feedback.success) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        } else {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text(
            feedback.message + " · " + Formatting.time(feedback.timeMillis),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun NoticeRow(text: String, color: Color) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(Icons.Filled.Warning, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = color)
    }
}

@Composable
private fun connectionColor(connection: ConnectionState): Color {
    if (connection is ConnectionState.Online) {
        return StatusColors.success()
    }
    if (connection is ConnectionState.Unreachable) {
        return MaterialTheme.colorScheme.error
    }
    return MaterialTheme.colorScheme.outline
}

private fun connectionText(connection: ConnectionState): String {
    if (connection is ConnectionState.Online) {
        return "Online"
    }
    if (connection is ConnectionState.Checking) {
        return "Checking…"
    }
    if (connection is ConnectionState.Unreachable) {
        return connection.message
    }
    return "Not checked yet"
}

private fun hasLocationPermission(context: Context): Boolean {
    val coarse = context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
    val fine = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
    return coarse == PackageManager.PERMISSION_GRANTED || fine == PackageManager.PERMISSION_GRANTED
}

private fun openAppSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

object RouteFormatting {
    fun duration(seconds: Double): String {
        val minutes = Math.round(seconds / 60).toInt()
        if (minutes < 60) {
            return "${maxOf(1, minutes)} min"
        }
        return "${minutes / 60} h " + String.format(Locale.US, "%02d", minutes % 60) + " min"
    }

    fun distance(meters: Double): String {
        if (meters < 1000) {
            return "${Math.round(meters)} m"
        }
        return String.format(Locale.US, "%.1f km", meters / 1000)
    }
}

private val MAP_BUTTON_SIZE = 52.dp
private val ZOOM_BUTTON_GAP = 8.dp
private val TOP_BAR_HEIGHT = 68.dp
private const val WIDE_PANEL_FRACTION = 0.32f
private val WIDE_PANEL_MIN_WIDTH = 270.dp
private val WIDE_PANEL_MAX_WIDTH = 360.dp
private val SEARCH_MAX_WIDTH = 520.dp
private val RESULTS_MAX_HEIGHT = 320.dp
private val CAR_LABEL_MAX_WIDTH = 140.dp
private val CHIP_HEIGHT = 40.dp
// the chips' row: the 48 dp touch height and its padding
private val CHIPS_ROW_HEIGHT = 60.dp
// the bottom buttons with their margin
private val BOTTOM_ROW_HEIGHT = 72.dp
private val NOTICE_MAX_WIDTH = 420.dp
private const val NOTICE_MILLIS = 4_000L
// the button says "Sent" this long, and a feedback older than this is not announced again (a rotated screen)
private const val SENT_MILLIS = 2_500L
private val PANEL_MAX_HEIGHT = 440.dp
private val SEND_BUTTON_HEIGHT = 56.dp
private const val UNPICKED_ROUTE_COLOR = 0xFF9AA5B1.toInt()
private const val MY_LOCATION_COLOR = 0xFF1A73E8.toInt()
