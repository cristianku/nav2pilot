package com.cristianku.nav2pilot.places

import com.cristianku.nav2pilot.model.Destination
import com.cristianku.nav2pilot.model.LatLng
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ParkingAvailabilityTest {
    private val now = Instant.parse("2026-11-21T12:00:00Z")
    private val reading = ParkingReading("bs-006", "City", "", LatLng(47.56, 7.59),
        now, ParkingStatus.COUNTED, 6, 60, "Parking API", "UTC", 300)

    @Test fun lightsRequireRecentExplicitCounts() {
        assertEquals(ParkingLevel.LOW, reading.stateAt(now).level)
        assertEquals(ParkingLevel.AVAILABLE, reading.copy(free = 7).stateAt(now).level)
        assertEquals("P 0", reading.copy(free = 0).stateAt(now).pinLabel)
        assertEquals("P ×", reading.copy(status = ParkingStatus.CLOSED, free = null).stateAt(now).pinLabel)
        assertEquals("P", reading.copy(free = 0).stateAt(now.plusSeconds(301)).pinLabel)
        assertEquals("P", reading.copy(free = null).stateAt(now).pinLabel)
    }

    @Test fun lookupUsesIdAndNeverQueriesForANonParkingFavorite() = runTest {
        val requests = mutableListOf<String>()
        val provider = ParkingAvailability(
            readingsIn = { error("Expected an ID lookup") },
            readingById = { requests.add(it); reading },
        )
        assertNull(provider.favorite(Destination(47.56, 7.59, "Home")))
        assertEquals(reading, provider.favorite(Destination(47.56, 7.59, "Old name",
            kind = "amenity:parking", parkingId = "legacy:id")))
        assertEquals(listOf("legacy:id"), requests)
    }

    @Test fun capacityAloneNeverSuppliesOccupancyAndNoReadingsKeepsThePin() {
        val json = JSONObject("""{"elements":[{"type":"node","id":51,"lat":47.56,"lon":7.59,"tags":{"amenity":"parking","capacity":"120"}}]}""")
        val osm = OverpassPlaces.parsePlaces(json, PlaceCategory.PARKING, LatLng(47.56, 7.59), 50)
        val pin = ParkingAvailability.merge(emptyList(), osm).single()
        assertEquals(120, pin.parkingCapacity)
        assertNull(pin.parkingReading)
    }
}
