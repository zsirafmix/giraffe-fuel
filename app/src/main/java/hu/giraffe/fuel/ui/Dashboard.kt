package hu.giraffe.fuel.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.giraffe.fuel.data.FuelEntry
import hu.giraffe.fuel.data.Vehicle
import hu.giraffe.fuel.domain.ConsumptionCalculator
import hu.giraffe.fuel.domain.Insights
import hu.giraffe.fuel.domain.StatsCalculator
import java.util.Calendar

@Composable
fun DashboardScreen(
    vehicles: List<Vehicle>,
    selected: Vehicle?,
    entries: List<FuelEntry>,
    onSelectVehicle: (Long) -> Unit,
    onNewFuel: () -> Unit,
    onAddVehicle: () -> Unit,
    onLoadDemo: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("GIRAFFE / FUEL", style = MaterialTheme.typography.labelLarge, color = Energy, fontSize = 13.sp)
        Text("Két fotó. Egy tankolás.\nMinden adat.", style = MaterialTheme.typography.headlineMedium)

        if (vehicles.isEmpty()) {
            InfoCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = Energy)
                    Text("Még nincs járműved", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Add hozzá az első járműved, vagy töltsd be a demóadatokat, " +
                            "hogy megnézd, hogyan néz ki az alkalmazás tankolásokkal.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onAddVehicle, Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Text("  Jármű hozzáadása")
                    }
                    OutlinedButton(onClick = onLoadDemo, Modifier.fillMaxWidth()) {
                        Text("Demóadatok betöltése")
                    }
                }
            }
            return@Column
        }

        // Járműválasztó
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            vehicles.forEach { v ->
                FilterChip(
                    selected = v.id == selected?.id,
                    onClick = { onSelectVehicle(v.id) },
                    label = { Text(v.name) }
                )
            }
        }

        val vehicle = selected ?: vehicles.first()
        val unit = vehicle.fuel.unit
        val segments = remember(entries) { ConsumptionCalculator.segments(entries) }
        val avgConsumption = remember(entries) { ConsumptionCalculator.weightedAverage(entries) }
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1); cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        val monthStart = cal.timeInMillis
        cal.add(Calendar.MONTH, -1); val prevMonthStart = cal.timeInMillis
        cal.timeInMillis = now; cal.set(Calendar.DAY_OF_YEAR, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        val yearStart = cal.timeInMillis

        val thisMonth = StatsCalculator.between(entries, monthStart, now)
        val prevMonth = StatsCalculator.between(entries, prevMonthStart, monthStart - 1)
        val thisYear = StatsCalculator.between(entries, yearStart, now)
        val last = entries.maxByOrNull { it.timestamp }
        val distance = StatsCalculator.distanceKm(entries)
        val costPerKm = if (distance > 0 && segments.isNotEmpty())
            segments.sumOf { it.costFt }.toDouble() / segments.sumOf { it.distanceKm } else null

        // Fő műszer: átlagfogyasztás
        InfoCard(Modifier.fillMaxWidth()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text("ÁTLAGFOGYASZTÁS", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                Box(contentAlignment = Alignment.Center) {
                    Gauge(avgConsumption, 3.0, 15.0)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            avgConsumption?.let { fmtNum(it) } ?: "–",
                            style = MaterialTheme.typography.displayLarge, color = Energy
                        )
                        Text("$unit/100 km", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                val trend = if (segments.size >= 2) {
                    val lastSeg = segments.last().consumptionPer100
                    val prevSeg = segments[segments.size - 2].consumptionPer100
                    (lastSeg - prevSeg) / prevSeg * 100
                } else null
                Text(
                    when {
                        avgConsumption == null -> "Két teletankolás után számoljuk ki"
                        trend == null -> "${segments.size} mérési időszak alapján"
                        trend <= 0 -> "Fogyasztási trend ↓ ${fmtNum(-trend, 1)}% az előző időszakhoz"
                        else -> "Fogyasztási trend ↑ ${fmtNum(trend, 1)}% az előző időszakhoz"
                    },
                    color = if ((trend ?: 0.0) > 0) Attention else Energy,
                    fontWeight = FontWeight.SemiBold
                )
                if (segments.any { it.uncertain }) {
                    Text("Kimaradt tankolás miatt egyes értékek pontatlanok lehetnek.",
                        color = Attention, fontSize = 12.sp)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("Kilométeróra", last?.odoKm?.let { fmtKm(it) } ?: "–", Modifier.weight(1f))
            StatTile("Költség / km", costPerKm?.let { "${fmtNum(it)} Ft" } ?: "–", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("Havi kiadás", fmtFt(thisMonth.totalCostFt), Modifier.weight(1f))
            StatTile("Előző hónap", fmtFt(prevMonth.totalCostFt), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("Éves kiadás", fmtFt(thisYear.totalCostFt), Modifier.weight(1f))
            StatTile("Utolsó ár", last?.let { "${fmtNum(it.unitPriceFt, 1)} Ft/$unit" } ?: "–", Modifier.weight(1f))
        }

        Button(
            onClick = onNewFuel,
            modifier = Modifier.fillMaxWidth().height(60.dp)
        ) {
            Icon(Icons.Filled.LocalGasStation, contentDescription = null)
            Text("   Új tankolás", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        if (last != null) {
            InfoCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("UTOLSÓ TANKOLÁS", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    Text(
                        "${fmtNum(last.amount)} $unit  •  ${fmtFt(last.totalFt)}" +
                            (if (last.station.isNotBlank()) "  •  ${last.station}" else ""),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(fmtDateTime(last.timestamp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        val insights = remember(entries) { Insights.generate(entries) }
        if (insights.isNotEmpty()) {
            InfoCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = Attention)
                        Text("  Intelligens elemzés", style = MaterialTheme.typography.titleMedium)
                    }
                    insights.forEach { Text("•  $it") }
                }
            }
        }

        if (segments.size >= 2) {
            InfoCard(Modifier.fillMaxWidth()) {
                Column {
                    Text("FOGYASZTÁSI TREND ($unit/100 KM)", style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    Spacer(Modifier.height(8.dp))
                    LineChart(segments.map { it.consumptionPer100 }, Modifier.fillMaxWidth().height(120.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
