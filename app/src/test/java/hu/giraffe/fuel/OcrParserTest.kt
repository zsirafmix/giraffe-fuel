package hu.giraffe.fuel

import hu.giraffe.fuel.domain.OcrParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OcrParserTest {

    @Test
    fun `cimkezett kut kijelzo`() {
        val text = """
            MOL
            ÖSSZEG 26350 Ft
            MENNYISÉG 42.50 L
            EGYSÉGÁR 620.0 Ft/L
            BENZIN 95
        """.trimIndent()
        val r = OcrParser.parsePump(text)
        assertEquals(42.5, r.amount!!, 0.01)
        assertEquals(26_350L, r.totalFt)
        assertEquals(620.0, r.unitPriceFt!!, 0.1)
        assertEquals("Mol", r.station)
        assertEquals("PETROL", r.fuelTypeName)
    }

    @Test
    fun `cimke nelkuli kijelzo matematikai harmassal`() {
        val r = OcrParser.parsePump("26350\n42,50\n620,0")
        assertEquals(42.5, r.amount!!, 0.01)
        assertEquals(26_350L, r.totalFt)
        assertEquals(620.0, r.unitPriceFt!!, 0.1)
    }

    @Test
    fun `ezres elvalaszto es tizedesvesszo`() {
        val r = OcrParser.parsePump("FIZETENDŐ 26 350 Ft\nMENNYISÉG 42,50 L")
        assertEquals(26_350L, r.totalFt)
        assertEquals(42.5, r.amount!!, 0.01)
        // Egységár számított érték
        assertEquals(620.0, r.unitPriceFt!!, 0.1)
    }

    @Test
    fun `ures szovegbol nem talal ki adatot`() {
        val r = OcrParser.parsePump("üdvözöljük")
        assertNull(r.amount)
        assertNull(r.totalFt)
    }

    @Test
    fun `muszerfal odo es atlagfogyasztas`() {
        val text = """
            128450 km
            TRIP A 342.5
            6.5 l/100km
        """.trimIndent()
        val r = OcrParser.parseDashboard(text)
        assertEquals(128_450L, r.odoKm)
        assertEquals(6.5, r.boardConsumption!!, 0.01)
    }

    @Test
    fun `dizel felismeres`() {
        assertEquals("DIESEL", OcrParser.detectFuel("DÍZEL gázolaj"))
        assertEquals("LPG", OcrParser.detectFuel("LPG autógáz"))
    }
}
