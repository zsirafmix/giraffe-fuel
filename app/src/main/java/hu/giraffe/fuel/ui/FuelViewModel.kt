package hu.giraffe.fuel.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import hu.giraffe.fuel.data.FuelDatabase
import hu.giraffe.fuel.data.FuelEntry
import hu.giraffe.fuel.data.FuelType
import hu.giraffe.fuel.data.ServiceEntry
import hu.giraffe.fuel.data.Vehicle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class ThemeMode { DARK, LIGHT, SYSTEM }

@OptIn(ExperimentalCoroutinesApi::class)
class FuelViewModel(app: Application) : AndroidViewModel(app) {

    private val db = FuelDatabase.get(app)
    private val prefs = app.getSharedPreferences("giraffe-fuel", Context.MODE_PRIVATE)

    val vehicles: StateFlow<List<Vehicle>> = db.vehicleDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedVehicleId = MutableStateFlow(
        prefs.getLong("selectedVehicleId", -1L).takeIf { it > 0 }
    )
    val selectedVehicleId: StateFlow<Long?> = _selectedVehicleId.asStateFlow()

    val entries: StateFlow<List<FuelEntry>> = _selectedVehicleId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else db.fuelDao().observeForVehicle(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val serviceEntries: StateFlow<List<ServiceEntry>> = _selectedVehicleId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else db.serviceDao().observeForVehicle(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _themeMode = MutableStateFlow(
        runCatching { ThemeMode.valueOf(prefs.getString("theme", "DARK") ?: "DARK") }
            .getOrDefault(ThemeMode.DARK)
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    init {
        // Ha még nincs kiválasztott jármű, az elsőt választjuk ki automatikusan.
        viewModelScope.launch {
            vehicles.collect { list ->
                val current = _selectedVehicleId.value
                if (list.isNotEmpty() && (current == null || list.none { it.id == current })) {
                    selectVehicle(list.first().id)
                }
                if (list.isEmpty()) _selectedVehicleId.value = null
            }
        }
    }

    fun selectVehicle(id: Long) {
        _selectedVehicleId.value = id
        prefs.edit().putLong("selectedVehicleId", id).apply()
    }

    fun setTheme(mode: ThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString("theme", mode.name).apply()
    }

    fun saveVehicle(vehicle: Vehicle, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = if (vehicle.id == 0L) db.vehicleDao().insert(vehicle)
            else { db.vehicleDao().update(vehicle); vehicle.id }
            selectVehicle(id)
            onDone(id)
        }
    }

    fun deleteVehicle(vehicle: Vehicle) {
        viewModelScope.launch { db.vehicleDao().delete(vehicle) }
    }

    fun saveEntry(entry: FuelEntry, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            if (entry.id == 0L) db.fuelDao().insert(entry) else db.fuelDao().update(entry)
            onDone()
        }
    }

    fun deleteEntry(entry: FuelEntry) {
        viewModelScope.launch { db.fuelDao().delete(entry) }
    }

    fun saveService(entry: ServiceEntry) {
        viewModelScope.launch { db.serviceDao().insert(entry) }
    }

    fun deleteService(entry: ServiceEntry) {
        viewModelScope.launch { db.serviceDao().delete(entry) }
    }

    fun deleteAllData() {
        viewModelScope.launch {
            db.fuelDao().deleteAll()
            db.serviceDao().deleteAll()
            vehicles.value.forEach { db.vehicleDao().delete(it) }
        }
    }

    /** Külön jelölt demójármű mintaadatokkal – a valódi adatokkal nem keveredik. */
    fun loadDemoData() {
        viewModelScope.launch {
            if (vehicles.value.any { it.isDemo }) {
                vehicles.value.firstOrNull { it.isDemo }?.let { selectVehicle(it.id) }
                return@launch
            }
            val id = db.vehicleDao().insert(
                Vehicle(
                    name = "Demó – Giraffe GT", make = "Giraffe", model = "GT",
                    year = 2022, plate = "DEMO-001", fuelType = FuelType.PETROL.name,
                    tankSize = 50.0, startOdoKm = 120_000, factoryConsumption = 6.2,
                    isDemo = true, note = "Mintaadatok a kipróbáláshoz. Bármikor törölhető."
                )
            )
            val cal = Calendar.getInstance()
            var odo = 120_000L
            // 8 tankolás az elmúlt hónapokban, ~6,5 l/100 km fogyasztással
            val amounts = listOf(42.5, 40.1, 44.0, 38.7, 41.3, 43.2, 39.8, 42.0)
            val prices = listOf(612.0, 618.0, 625.0, 619.0, 630.0, 622.0, 615.0, 620.0)
            val stations = listOf("MOL", "Shell", "OMV", "MOL", "Orlen", "Shell", "MOL", "OMV")
            amounts.forEachIndexed { i, amount ->
                cal.timeInMillis = System.currentTimeMillis()
                cal.add(Calendar.DAY_OF_YEAR, -(amounts.size - i) * 24)
                if (i > 0) odo += (amounts[i] / 6.5 * 100).toLong()
                db.fuelDao().insert(
                    FuelEntry(
                        vehicleId = id, timestamp = cal.timeInMillis,
                        amount = amount, totalFt = Math.round(amount * prices[i]),
                        unitPriceFt = prices[i], odoKm = odo,
                        boardConsumption = 6.3 + (i % 3) * 0.15,
                        fullTank = true, station = stations[i],
                        fuelType = FuelType.PETROL.name, paymentMethod = "Bankkártya"
                    )
                )
            }
            selectVehicle(id)
        }
    }

    fun deleteDemoData() {
        viewModelScope.launch { db.vehicleDao().deleteDemo() }
    }

    // ---- Export ----

    fun buildCsv(vehicle: Vehicle?, entries: List<FuelEntry>): String {
        val sb = StringBuilder()
        sb.appendLine("GIRAFFE Fuel export – ${vehicle?.name ?: ""}")
        sb.appendLine("Dátum;Benzinkút;Üzemanyag;Mennyiség;Egységár (Ft);Végösszeg (Ft);Kilométeróra;Teletank;Megjegyzés")
        entries.sortedBy { it.timestamp }.forEach { e ->
            sb.appendLine(
                listOf(
                    fmtDateTime(e.timestamp), e.station, e.fuelType,
                    e.amount.toString().replace('.', ','), e.unitPriceFt.toString().replace('.', ','),
                    e.totalFt.toString(), e.odoKm?.toString() ?: "",
                    if (e.fullTank) "igen" else "nem", e.note.replace(";", ",")
                ).joinToString(";")
            )
        }
        return sb.toString()
    }

    fun buildJson(vehicle: Vehicle?, entries: List<FuelEntry>, service: List<ServiceEntry>): String {
        fun esc(s: String) = s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
        val sb = StringBuilder()
        sb.appendLine("{")
        sb.appendLine("  \"app\": \"GIRAFFE Fuel\", \"version\": \"1.0.0\",")
        sb.appendLine("  \"vehicle\": {\"name\": \"${esc(vehicle?.name ?: "")}\", \"plate\": \"${esc(vehicle?.plate ?: "")}\"},")
        sb.appendLine("  \"fuelEntries\": [")
        entries.sortedBy { it.timestamp }.forEachIndexed { i, e ->
            sb.append("    {\"timestamp\": ${e.timestamp}, \"amount\": ${e.amount}, \"totalFt\": ${e.totalFt}, ")
            sb.append("\"unitPriceFt\": ${e.unitPriceFt}, \"odoKm\": ${e.odoKm ?: "null"}, ")
            sb.append("\"fullTank\": ${e.fullTank}, \"station\": \"${esc(e.station)}\", \"note\": \"${esc(e.note)}\"}")
            sb.appendLine(if (i < entries.size - 1) "," else "")
        }
        sb.appendLine("  ],")
        sb.appendLine("  \"serviceEntries\": [")
        service.forEachIndexed { i, s ->
            sb.append("    {\"timestamp\": ${s.timestamp}, \"category\": \"${esc(s.category)}\", ")
            sb.append("\"title\": \"${esc(s.title)}\", \"costFt\": ${s.costFt}}")
            sb.appendLine(if (i < service.size - 1) "," else "")
        }
        sb.appendLine("  ]")
        sb.appendLine("}")
        return sb.toString()
    }
}
