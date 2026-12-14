package hu.giraffe.fuel

import hu.giraffe.fuel.data.FuelEntry
import hu.giraffe.fuel.domain.ConsumptionCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConsumptionTest {

    private fun entry(id: Long, ts: Long, amount: Double, odo: Long, full: Boolean = true, price: Double = 620.0) =
        FuelEntry(
            id = id, vehicleId = 1, timestamp = ts, amount = amount,
            totalFt = Math.round(amount * price), unitPriceFt = price,
            odoKm = odo, fullTank = full
        )

    @Test
    fun `ket teletankolas kozott helyes fogyasztas`() {
        val entries = listOf(
            entry(1, 1_000, 40.0, 100_000),
            entry(2, 2_000, 32.5, 100_500) // 32,5 L / 500 km = 6,5 l/100 km
        )
        val segs = ConsumptionCalculator.segments(entries)
        assertEquals(1, segs.size)
        assertEquals(6.5, segs[0].consumptionPer100, 0.001)
        assertEquals(500, segs[0].distanceKm)
    }

    @Test
    fun `kezdo teletank mennyisege nem szamit bele`() {
        val entries = listOf(
            entry(1, 1_000, 50.0, 100_000),
            entry(2, 2_000, 30.0, 100_500)
        )
        // Csak a második tankolás 30 litere számít: 6,0 l/100 km
        assertEquals(6.0, ConsumptionCalculator.segments(entries)[0].consumptionPer100, 0.001)
    }

    @Test
    fun `reszleges tankolasok beleszamitanak`() {
        val entries = listOf(
            entry(1, 1_000, 40.0, 100_000),
            entry(2, 2_000, 10.0, 100_200, full = false),
            entry(3, 3_000, 22.5, 100_500)
        )
        // (10 + 22,5) / 500 * 100 = 6,5
        assertEquals(6.5, ConsumptionCalculator.segments(entries)[0].consumptionPer100, 0.001)
    }

    @Test
    fun `elso tankolasnal nincs hamis fogyasztas`() {
        val entries = listOf(entry(1, 1_000, 40.0, 100_000))
        assertTrue(ConsumptionCalculator.segments(entries).isEmpty())
        assertNull(ConsumptionCalculator.weightedAverage(entries))
    }

    @Test
    fun `kimaradt tankolas bizonytalanna tesz`() {
        val entries = listOf(
            entry(1, 1_000, 40.0, 100_000),
            entry(2, 2_000, 32.5, 100_500).copy(missedPrevious = true)
        )
        assertTrue(ConsumptionCalculator.segments(entries)[0].uncertain)
    }

    @Test
    fun `harmadik ertek kiszamitasa`() {
        val (a, p, t) = ConsumptionCalculator.completeTriple(42.5, 620.0, null)
        assertEquals(26_350L, t)
        val (a2, _, _) = ConsumptionCalculator.completeTriple(null, 620.0, 26_350)
        assertEquals(42.5, a2!!, 0.001)
        val (_, p3, _) = ConsumptionCalculator.completeTriple(42.5, null, 26_350)
        assertEquals(620.0, p3!!, 0.001)
    }

    @Test
    fun `ar ellenorzes elteres`() {
        val dev = ConsumptionCalculator.priceCheckDeviation(42.5, 620.0, 26_350)
        assertEquals(0.0, dev!!, 0.001)
        val bad = ConsumptionCalculator.priceCheckDeviation(42.5, 620.0, 20_000)
        assertTrue(bad!! > 0.02)
    }
}
