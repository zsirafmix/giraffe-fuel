package hu.giraffe.fuel.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class FuelType(val label: String, val unit: String) {
    PETROL("Benzin", "L"),
    DIESEL("Dízel", "L"),
    HYBRID("Hibrid (benzin)", "L"),
    PHEV("Plug-in hibrid", "L"),
    ELECTRIC("Elektromos", "kWh"),
    LPG("LPG", "L"),
    CNG("CNG", "kg"),
    OTHER("Egyéb", "L")
}

@Entity(tableName = "vehicles")
data class Vehicle(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val make: String = "",
    val model: String = "",
    val year: Int? = null,
    val plate: String = "",
    val fuelType: String = FuelType.PETROL.name,
    val tankSize: Double? = null,
    val startOdoKm: Long? = null,
    val factoryConsumption: Double? = null,
    val note: String = "",
    val isDemo: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    val fuel: FuelType get() = runCatching { FuelType.valueOf(fuelType) }.getOrDefault(FuelType.PETROL)
}

@Entity(
    tableName = "fuel_entries",
    foreignKeys = [ForeignKey(
        entity = Vehicle::class, parentColumns = ["id"], childColumns = ["vehicleId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("vehicleId"), Index("timestamp")]
)
data class FuelEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vehicleId: Long,
    val timestamp: Long,
    /** Tankolt mennyiség literben (elektromosnál kWh, CNG-nél kg). */
    val amount: Double,
    /** Fizetett végösszeg forintban (egész, hogy ne legyen lebegőpontos pénzhiba). */
    val totalFt: Long,
    /** Egységár Ft/egység. */
    val unitPriceFt: Double,
    val odoKm: Long? = null,
    val tripKm: Double? = null,
    val boardConsumption: Double? = null,
    val fullTank: Boolean = true,
    /** Kimaradt előző tankolás – a fogyasztás pontatlan lehet. */
    val missedPrevious: Boolean = false,
    val station: String = "",
    val fuelType: String = FuelType.PETROL.name,
    val discountFt: Long = 0,
    val paymentMethod: String = "",
    val note: String = "",
    val pumpPhotoPath: String? = null,
    val dashPhotoPath: String? = null,
    val receiptPhotoPath: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val placeName: String = ""
)

@Entity(
    tableName = "service_entries",
    foreignKeys = [ForeignKey(
        entity = Vehicle::class, parentColumns = ["id"], childColumns = ["vehicleId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("vehicleId"), Index("timestamp")]
)
data class ServiceEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vehicleId: Long,
    val timestamp: Long,
    val category: String,
    val title: String,
    val costFt: Long,
    val odoKm: Long? = null,
    val note: String = ""
)

object ServiceCategories {
    val all = listOf(
        "Olajcsere", "Szűrőcsere", "Gumicsere", "Javítás", "Alkatrész",
        "Műszaki vizsga", "Kötelező biztosítás", "Casco", "Autópálya-matrica",
        "Parkolás", "Autómosás", "Adó", "Egyéb"
    )
}
