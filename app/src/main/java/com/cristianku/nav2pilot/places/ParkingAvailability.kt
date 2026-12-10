package com.cristianku.nav2pilot.places

import com.cristianku.nav2pilot.mapbox.RouteShaping
import com.cristianku.nav2pilot.model.LatLng
import com.cristianku.nav2pilot.model.Destination
import java.time.Instant
import java.util.Locale

enum class ParkingStatus { COUNTED, CLOSED, UNKNOWN }

enum class ParkingLevel { AVAILABLE, LOW, FULL, CLOSED, UNKNOWN }

data class ParkingState(val level: ParkingLevel, val free: Int? = null) {
    val pinLabel: String get() = when {
        free != null -> "P $free"
        level == ParkingLevel.CLOSED -> "P ×"
        else -> "P"
    }
}

fun ParkingReading?.stateAt(now: Instant): ParkingState {
    if (this == null || !isFresh(now)) return ParkingState(ParkingLevel.UNKNOWN)
    if (status == ParkingStatus.CLOSED) return ParkingState(ParkingLevel.CLOSED)
    val count = vacancies(now) ?: return ParkingState(ParkingLevel.UNKNOWN)
    return ParkingState(when {
        count == 0 -> ParkingLevel.FULL
        count <= 5 || (total != null && count.toLong() * 10 <= total) -> ParkingLevel.LOW
        else -> ParkingLevel.AVAILABLE
    }, count)
}

data class ParkingReading(
    val id: String, val title: String, val address: String, val point: LatLng,
    val published: Instant?, val status: ParkingStatus, val free: Int?, val total: Int?,
    val source: String, val zone: String, val maxAgeSeconds: Long,
) {
    fun isFresh(now: Instant): Boolean = published != null &&
        !published.isAfter(now.plusSeconds(60)) && !published.isBefore(now.minusSeconds(maxAgeSeconds))

    fun vacancies(now: Instant): Int? = free?.takeIf {
        isFresh(now) && status == ParkingStatus.COUNTED && it >= 0 && (total == null || total > 0 && it <= total)
    }

    fun matches(p: Place): Boolean {
        if (RouteShaping.distanceMeters(point, LatLng(p.latitude, p.longitude)) > 150) return false
        fun words(text: String) = text.lowercase(Locale.ROOT).replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
        fun name(text: String) = words(text).split(' ').filterNot {
            it in setOf("parkhaus", "parking", "garage", "parcheggio") || (zone == "Europe/Zurich" && it == "basel")
        }.joinToString(" ")
        val placeName = name(p.name)
        val street = words(p.details.substringBefore(','))
        return (placeName.isNotEmpty() && placeName == name(title)) ||
            (placeName.isEmpty() && street.any(Char::isDigit) && street == words(address.substringBefore(',')))
    }
}

/** Optional availability service. Place discovery does not depend on it. */
class ParkingAvailability(
    private val readingsIn: suspend (MapArea) -> List<ParkingReading>,
    private val readingById: suspend (String) -> ParkingReading?,
) {
    suspend fun placesIn(area: MapArea): List<Place> {
        val center = area.center()
        return readingsIn(area).filter {
            it.point.latitude in area.south..area.north && it.point.longitude in area.west..area.east
        }.distinctBy { it.id }.sortedBy { RouteShaping.distanceMeters(center, it.point) }.take(100).map {
            Place(PlaceCategory.PARKING, it.point.latitude, it.point.longitude, it.title, it.address,
                "amenity:parking", parkingReading = it)
        }
    }

    suspend fun favorite(destination: Destination): ParkingReading? {
        if (!destination.isParking) return null
        if (destination.parkingId.isNotBlank()) return readingById(destination.parkingId)
        val area = MapArea.around(LatLng(destination.latitude, destination.longitude), 250.0)
        return matchFavorite(destination, readingsIn(area))
    }

    companion object {
        fun matchFavorite(destination: Destination, candidates: List<ParkingReading>): ParkingReading? {
            if (!destination.isParking) return null
            if (destination.parkingId.isNotEmpty()) return candidates.singleOrNull { it.id == destination.parkingId }
            val pin = Place(PlaceCategory.PARKING, destination.latitude, destination.longitude, destination.name, destination.details)
            return candidates.singleOrNull { it.matches(pin) }
        }
        /** Keep ambiguous neighbours separate: the wrong garage's count is worse than no count. */
        fun merge(official: List<Place>, osm: List<Place>): List<Place> {
            if (official.isEmpty() || osm.isEmpty()) return official + osm
            val remaining = osm.toMutableList()
            return official.map { pin ->
                val match = osm.singleOrNull { pin.parkingReading?.matches(it) == true }
                if (match == null || official.count { it.parkingReading?.matches(match) == true } != 1) pin else {
                    remaining.remove(match)
                    pin.copy(info = match.info, parkingNotes = match.parkingNotes, osmId = match.osmId,
                        parkingCapacity = match.parkingCapacity)
                }
            } + remaining
        }
    }
}
