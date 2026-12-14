package hu.giraffe.fuel

import hu.giraffe.fuel.domain.StationFinder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StationFinderTest {

    // Valós Nominatim-válasz részlete (Veszprém, OMV) alapján
    private val nominatimJson = """
        [
          {"place_id":1,"osm_type":"node","lat":"47.0944950","lon":"17.9164755",
           "category":"amenity","type":"fuel","name":"OMV",
           "display_name":"OMV, 12, Budapest út, Veszprém",
           "address":{"amenity":"OMV","house_number":"12","road":"Budapest út","city":"Veszprém"},
           "extratags":{"operator":"OMV Hungária Kft."}},
          {"place_id":2,"osm_type":"node","lat":"47.0931000","lon":"17.9091000",
           "category":"amenity","type":"cafe","name":"Kávézó",
           "address":{"city":"Veszprém"},"extratags":{}}
        ]
    """.trimIndent()

    @Test
    fun `nominatim valasz feldolgozasa csak benzinkutakkal`() {
        val found = StationFinder.parseNominatim(nominatimJson, 47.0930, 17.9090)
        assertEquals(1, found.size)
        assertEquals("OMV", found[0].name)
        assertEquals("Veszprém, Budapest út 12", found[0].address)
        assertEquals("OMV – Veszprém, Budapest út 12", found[0].displayName)
        assertTrue(found[0].distanceM in 500..700)
    }

    @Test
    fun `tavoli talalat kiszurve`() {
        val found = StationFinder.parseNominatim(nominatimJson, 47.5000, 19.0500)
        assertTrue(found.isEmpty())
    }

    private val overpassJson = """
        {"elements":[
          {"type":"way","id":10,"center":{"lat":47.0932,"lon":17.9093},
           "tags":{"amenity":"fuel","brand":"MOL","addr:city":"Veszprém","addr:street":"Almádi út","addr:housenumber":"1"}},
          {"type":"node","id":11,"lat":47.0950,"lon":17.9150,
           "tags":{"amenity":"fuel","name":"Shell"}}
        ]}
    """.trimIndent()

    @Test
    fun `overpass valasz feldolgozasa tavolsag szerint rendezve`() {
        val found = StationFinder.parseOverpass(overpassJson, 47.0930, 17.9090)
        assertEquals(2, found.size)
        assertEquals("MOL", found[0].name)
        assertEquals("MOL – Veszprém, Almádi út 1", found[0].displayName)
        assertEquals("Shell", found[1].name)
        assertTrue(found[0].distanceM < found[1].distanceM)
    }

    @Test
    fun `tavolsagszamitas ellenorzese`() {
        // Ugyanaz a pont: 0 m; ~0,01 fok szélesség: ~1112 m
        assertEquals(0, StationFinder.distanceM(47.093, 17.909, 47.093, 17.909))
        val d = StationFinder.distanceM(47.093, 17.909, 47.103, 17.909)
        assertTrue(d in 1100..1125)
    }

    @Test
    fun `cim osszeallitasa hianyzo mezokkel`() {
        assertEquals("Veszprém", StationFinder.buildAddress("Veszprém", "", ""))
        assertEquals("Budapest út 12", StationFinder.buildAddress("", "Budapest út", "12"))
        assertEquals("", StationFinder.buildAddress("", "", ""))
    }
}
