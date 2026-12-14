package hu.giraffe.fuel.ui

import android.Manifest
import android.content.Context
import android.graphics.BitmapFactory
import android.location.Geocoder
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.giraffe.fuel.data.FuelEntry
import hu.giraffe.fuel.data.FuelType
import hu.giraffe.fuel.data.Vehicle
import hu.giraffe.fuel.domain.ConsumptionCalculator
import hu.giraffe.fuel.domain.OcrParser
import hu.giraffe.fuel.domain.StationCandidate
import hu.giraffe.fuel.domain.StationFinder
import hu.giraffe.fuel.ocr.OcrEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class WizardStep { PUMP, DASH, REVIEW }
private enum class PhotoTarget { PUMP, DASH, RECEIPT }

@Composable
fun NewFuelScreen(
    vehicle: Vehicle,
    entries: List<FuelEntry>,
    editing: FuelEntry?,
    onSave: (FuelEntry) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("giraffe-fuel-draft", Context.MODE_PRIVATE) }
    val draft = remember { if (editing == null) prefs.all.mapValues { it.value.toString() } else emptyMap() }

    var step by remember { mutableStateOf(if (editing != null) WizardStep.REVIEW else WizardStep.PUMP) }
    var capturing by remember { mutableStateOf<PhotoTarget?>(null) }
    var ocrRunning by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    var amount by remember { mutableStateOf(editing?.amount?.toString()?.replace('.', ',') ?: draft["amount"] ?: "") }
    var total by remember { mutableStateOf(editing?.totalFt?.toString() ?: draft["total"] ?: "") }
    var price by remember { mutableStateOf(editing?.unitPriceFt?.toString()?.replace('.', ',') ?: draft["price"] ?: "") }
    var odo by remember { mutableStateOf(editing?.odoKm?.toString() ?: draft["odo"] ?: "") }
    var trip by remember { mutableStateOf(editing?.tripKm?.toString()?.replace('.', ',') ?: draft["trip"] ?: "") }
    var board by remember { mutableStateOf(editing?.boardConsumption?.toString()?.replace('.', ',') ?: draft["board"] ?: "") }
    var station by remember { mutableStateOf(editing?.station ?: draft["station"] ?: "") }
    var note by remember { mutableStateOf(editing?.note ?: draft["note"] ?: "") }
    var discount by remember { mutableStateOf(editing?.discountFt?.takeIf { it > 0 }?.toString() ?: "") }
    var fullTank by remember { mutableStateOf(editing?.fullTank ?: true) }
    var missed by remember { mutableStateOf(editing?.missedPrevious ?: false) }
    var fuelType by remember {
        mutableStateOf(
            editing?.let { runCatching { FuelType.valueOf(it.fuelType) }.getOrNull() } ?: vehicle.fuel
        )
    }
    var payment by remember { mutableStateOf(editing?.paymentMethod?.ifBlank { "Bankkártya" } ?: "Bankkártya") }
    var pumpPhoto by remember { mutableStateOf(editing?.pumpPhotoPath) }
    var dashPhoto by remember { mutableStateOf(editing?.dashPhotoPath) }
    var receiptPhoto by remember { mutableStateOf(editing?.receiptPhotoPath) }
    var latitude by remember { mutableStateOf(editing?.latitude) }
    var longitude by remember { mutableStateOf(editing?.longitude) }
    var placeName by remember { mutableStateOf(editing?.placeName ?: "") }
    val dateFormat = remember { SimpleDateFormat("yyyy.MM.dd HH:mm", Locale("hu", "HU")) }
    var dateText by remember {
        mutableStateOf(dateFormat.format(Date(editing?.timestamp ?: System.currentTimeMillis())))
    }
    var calculatedNote by remember { mutableStateOf<String?>(null) }
    var stationCandidates by remember { mutableStateOf<List<StationCandidate>>(emptyList()) }
    var identifyingStation by remember { mutableStateOf(false) }
    var identifyMessage by remember { mutableStateOf<String?>(null) }

    // Piszkozat automatikus mentése (váratlan bezárás ellen)
    LaunchedEffect(amount, total, price, odo, trip, board, station, note) {
        if (editing == null) {
            prefs.edit()
                .putString("amount", amount).putString("total", total).putString("price", price)
                .putString("odo", odo).putString("trip", trip).putString("board", board)
                .putString("station", station).putString("note", note)
                .apply()
        }
    }

    fun applyPumpOcr(text: String) {
        val r = OcrParser.parsePump(text)
        r.amount?.let { amount = fmtNum(it) }
        r.totalFt?.let { total = it.toString() }
        r.unitPriceFt?.let { price = fmtNum(it, 1) }
        r.station?.let { if (station.isBlank()) station = it }
        r.fuelTypeName?.let { name ->
            runCatching { FuelType.valueOf(name) }.getOrNull()?.let { fuelType = it }
        }
        calculatedNote = if (r.calculatedFields.isNotEmpty())
            "Egy érték matematikailag számított – kérlek, ellenőrizd." else null
        message = when {
            r.amount != null && r.totalFt != null ->
                "Felismert adat • szerkeszthető: ${fmtNum(r.amount)} ${vehicle.fuel.unit} / ${fmtFt(r.totalFt)}"
            r.amount != null || r.totalFt != null ->
                "Részben felismert adat – a hiányzó mezőket töltsd ki kézzel."
            else -> "Nem sikerült adatot felismerni a képről. Próbáld közelebbről, tükröződés nélkül, vagy írd be kézzel."
        }
    }

    fun applyDashOcr(text: String) {
        val r = OcrParser.parseDashboard(text)
        r.odoKm?.let { odo = it.toString() }
        r.tripKm?.let { trip = fmtNum(it, 1) }
        r.boardConsumption?.let { board = fmtNum(it, 1) }
        message = when {
            r.odoKm != null -> "Felismert adat • szerkeszthető: ${fmtKm(r.odoKm)}"
            else -> "A kilométeróra-állást nem sikerült felismerni. Írd be kézzel, vagy fotózd újra közelebbről."
        }
    }

    fun processPhoto(target: PhotoTarget, file: File) {
        when (target) {
            PhotoTarget.PUMP -> pumpPhoto = file.absolutePath
            PhotoTarget.DASH -> dashPhoto = file.absolutePath
            PhotoTarget.RECEIPT -> receiptPhoto = file.absolutePath
        }
        ocrRunning = true
        message = "Szövegfelismerés folyamatban…"
        scope.launch {
            try {
                val text = OcrEngine.recognizeFile(context, file)
                if (target == PhotoTarget.DASH) applyDashOcr(text) else applyPumpOcr(text)
            } catch (e: Exception) {
                message = "A szövegfelismerés nem sikerült (${e.message}). Az adatokat kézzel is beírhatod."
            } finally {
                ocrRunning = false
            }
        }
    }

    var galleryTarget by remember { mutableStateOf(PhotoTarget.PUMP) }
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val file = withContext(Dispatchers.IO) {
                    val dir = File(context.filesDir, "photos").apply { mkdirs() }
                    val out = File(dir, "gallery_${System.currentTimeMillis()}.jpg")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        out.outputStream().use { input.copyTo(it) }
                    }
                    out
                }
                processPhoto(galleryTarget, file)
            }
        }
    }

    // Benzinkút azonosítása GPS alapján, internetről (OpenStreetMap).
    // Csak a felhasználó által indított helyrögzítéskor fut; a talált név
    // mindig felülírható kézzel, és üres mezőbe csak közeli találat kerül be
    // automatikusan.
    fun identifyStation(lat: Double, lon: Double) {
        identifyingStation = true
        identifyMessage = "Benzinkút keresése a GPS-koordináták alapján…"
        stationCandidates = emptyList()
        scope.launch {
            val result = withContext(Dispatchers.IO) { StationFinder.findNearby(lat, lon) }
            identifyingStation = false
            when (result) {
                is StationFinder.Result.Found -> {
                    stationCandidates = result.candidates
                    val nearest = result.candidates.first()
                    if (station.isBlank() && nearest.distanceM <= 250) {
                        station = nearest.displayName
                        identifyMessage = "Azonosított benzinkút: ${nearest.displayName} " +
                            "(${nearest.distanceM} m). Ha nem ez az, válassz másik jelöltet, vagy írd át kézzel."
                    } else {
                        identifyMessage = "Talált benzinkutak a közelben – koppints arra, ahol tankoltál:"
                    }
                }
                StationFinder.Result.NoneNearby ->
                    identifyMessage = "1 km-en belül nem találtunk benzinkutat az OpenStreetMap adataiban. " +
                        "A kút neve kézzel is beírható."
                is StationFinder.Result.Failed -> identifyMessage = result.reason
            }
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch {
                val loc = withContext(Dispatchers.IO) { lastKnownLocation(context) }
                if (loc != null) {
                    latitude = loc.first; longitude = loc.second
                    placeName = withContext(Dispatchers.IO) { reverseGeocode(context, loc.first, loc.second) }
                    message = "Helyszín rögzítve${if (placeName.isNotBlank()) ": $placeName" else ""}."
                    identifyStation(loc.first, loc.second)
                } else {
                    message = "Nem érhető el GPS-jel. A koordináták nélkül is menthetsz, a helyszínt később is megadhatod."
                }
            }
        } else {
            message = "Helyengedély nélkül a koordináták nem rögzülnek – ez nem kötelező."
        }
    }

    capturing?.let { target ->
        CameraCapture(
            title = when (target) {
                PhotoTarget.PUMP -> "01 • Kút kijelzője"
                PhotoTarget.DASH -> "02 • Műszerfal"
                PhotoTarget.RECEIPT -> "Blokk / számla"
            },
            guideText = when (target) {
                PhotoTarget.PUMP -> "Illeszd a kijelzőt a keretbe: mennyiség, végösszeg, egységár."
                PhotoTarget.DASH -> "Illeszd a műszerfalat a keretbe: kilométeróra-állás legyen olvasható."
                PhotoTarget.RECEIPT -> "Illeszd a blokkot a keretbe, egyenesben és élesen."
            },
            onCaptured = { file ->
                capturing = null
                processPhoto(target, file)
            },
            onClose = { capturing = null }
        )
        return
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            if (editing != null) "Tankolás szerkesztése" else "Új tankolás – ${vehicle.name}",
            style = MaterialTheme.typography.headlineMedium
        )
        // Lépésjelző
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                WizardStep.PUMP to "01 Kút",
                WizardStep.DASH to "02 Műszerfal",
                WizardStep.REVIEW to "03 Ellenőrzés"
            ).forEach { (s, label) ->
                FilterChip(selected = step == s, onClick = { step = s }, label = { Text(label) })
            }
        }
        if (ocrRunning) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator()
                Text("Offline szövegfelismerés…")
            }
        }
        message?.let {
            InfoCard(Modifier.fillMaxWidth()) { Text(it) }
        }

        when (step) {
            WizardStep.PUMP -> {
                Text("Fotózd le a benzinkút kijelzőjét, vagy a blokkot.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                PhotoPreview(pumpPhoto ?: receiptPhoto)
                Button(onClick = { capturing = PhotoTarget.PUMP }, Modifier.fillMaxWidth().height(56.dp)) {
                    Icon(Icons.Filled.PhotoCamera, contentDescription = null)
                    Text("   Kút kijelzőjének fotózása", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = { capturing = PhotoTarget.RECEIPT }, Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.PhotoCamera, contentDescription = null)
                    Text("   Blokk / számla fotózása")
                }
                OutlinedButton(
                    onClick = { galleryTarget = PhotoTarget.PUMP; galleryLauncher.launch("image/*") },
                    Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                    Text("   Kép választása galériából")
                }
                if (amount.isNotBlank() || total.isNotBlank()) {
                    InfoCard(Modifier.fillMaxWidth()) {
                        Text(
                            "Eddig felismerve: ${amount.ifBlank { "?" }} ${vehicle.fuel.unit} / " +
                                "${total.ifBlank { "?" }} Ft" +
                                if (price.isNotBlank()) "  •  $price Ft/${vehicle.fuel.unit}" else "",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Button(onClick = { step = WizardStep.DASH }, Modifier.fillMaxWidth().height(52.dp)) {
                    Text("Tovább a műszerfalhoz")
                }
                OutlinedButton(onClick = { step = WizardStep.REVIEW }, Modifier.fillMaxWidth()) {
                    Text("Kézi adatbevitel")
                }
            }
            WizardStep.DASH -> {
                Text("Fotózd le a műszerfalat álló helyzetben.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                PhotoPreview(dashPhoto)
                Button(onClick = { capturing = PhotoTarget.DASH }, Modifier.fillMaxWidth().height(56.dp)) {
                    Icon(Icons.Filled.PhotoCamera, contentDescription = null)
                    Text("   Műszerfal fotózása", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { galleryTarget = PhotoTarget.DASH; galleryLauncher.launch("image/*") },
                    Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                    Text("   Kép választása galériából")
                }
                if (odo.isNotBlank()) {
                    InfoCard(Modifier.fillMaxWidth()) {
                        Text("Felismert kilométeróra-állás: $odo km", fontWeight = FontWeight.SemiBold)
                    }
                }
                Button(onClick = { step = WizardStep.REVIEW }, Modifier.fillMaxWidth().height(52.dp)) {
                    Text("Tovább az ellenőrzéshez")
                }
                OutlinedButton(onClick = { step = WizardStep.REVIEW }, Modifier.fillMaxWidth()) {
                    Text("Kihagyom, kézzel írom be")
                }
            }
            WizardStep.REVIEW -> {
                Text("Ellenőrzés és mentés", style = MaterialTheme.typography.titleLarge)
                Text("Minden mező szerkeszthető. A sárgával jelölt értékeket ellenőrizd különösen.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                calculatedNote?.let { Text(it, color = Attention, fontWeight = FontWeight.SemiBold) }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PhotoPreview(pumpPhoto ?: receiptPhoto, Modifier.weight(1f))
                    PhotoPreview(dashPhoto, Modifier.weight(1f))
                }

                val amountVal = parseUserDouble(amount)
                val totalVal = parseUserLong(total)
                val priceVal = parseUserDouble(price)
                val deviation = ConsumptionCalculator.priceCheckDeviation(amountVal, priceVal, totalVal)
                val prevOdo = entries.filter { it.id != (editing?.id ?: -1L) }.mapNotNull { it.odoKm }.maxOrNull()
                val odoVal = parseUserLong(odo)

                NumberField("Tankolt mennyiség", amount, { amount = it },
                    suffix = vehicle.fuel.unit,
                    warning = amount.isNotBlank() && amountVal == null,
                    helper = if (amount.isBlank()) "Hiányzó adat – töltsd ki" else null)
                NumberField("Fizetendő végösszeg", total, { total = it }, suffix = "Ft",
                    warning = total.isNotBlank() && totalVal == null,
                    helper = if (total.isBlank()) "Hiányzó adat – töltsd ki" else null)
                NumberField("Egységár", price, { price = it }, suffix = "Ft/${vehicle.fuel.unit}",
                    helper = when {
                        deviation != null && deviation > 0.02 ->
                            "⚠ Mennyiség × ár eltér a végösszegtől (${fmtNum(deviation * 100, 1)}%). Kedvezmény esetén rendben lehet."
                        deviation != null -> "✓ Mennyiség × ár ≈ végösszeg"
                        else -> null
                    },
                    warning = deviation != null && deviation > 0.02)
                // Hiányzó harmadik érték automatikus számítása gombbal
                if (listOf(amountVal, priceVal, totalVal).count { it != null } == 2) {
                    OutlinedButton(onClick = {
                        val (a, p, t) = ConsumptionCalculator.completeTriple(amountVal, priceVal, totalVal)
                        a?.let { amount = fmtNum(it) }
                        p?.let { price = fmtNum(it, 1) }
                        t?.let { total = it.toString() }
                        calculatedNote = "Egy érték matematikailag számított – kérlek, ellenőrizd."
                    }, Modifier.fillMaxWidth()) {
                        Text("Hiányzó érték kiszámítása")
                    }
                }
                NumberField("Kilométeróra-állás (ODO)", odo, { odo = it }, suffix = "km",
                    warning = odoVal != null && prevOdo != null && odoVal < prevOdo,
                    helper = when {
                        odoVal != null && prevOdo != null && odoVal < prevOdo ->
                            "⚠ Kisebb az előző rögzített állásnál (${fmtKm(prevOdo)}). Ellenőrizd!"
                        prevOdo != null -> "Előző állás: ${fmtKm(prevOdo)}"
                        else -> null
                    })
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NumberField("Napi számláló (TRIP)", trip, { trip = it }, Modifier.weight(1f), suffix = "km")
                    NumberField("Fedélzeti átlag", board, { board = it }, Modifier.weight(1f),
                        suffix = "${vehicle.fuel.unit}/100 km")
                }
                TextFieldSimple("Benzinkút neve", station, { station = it })
                Text("Üzemanyag típusa", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(FuelType.PETROL, FuelType.DIESEL, FuelType.LPG, FuelType.ELECTRIC).forEach { ft ->
                        FilterChip(selected = fuelType == ft, onClick = { fuelType = ft },
                            label = { Text(ft.label) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Teletankolás", fontWeight = FontWeight.SemiBold)
                        Text("A fogyasztást teletankolástól teletankolásig számoljuk.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                    Switch(checked = fullTank, onCheckedChange = { fullTank = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Kimaradt előző tankolás", fontWeight = FontWeight.SemiBold)
                        Text("Ilyenkor a számított fogyasztás pontatlan lehet.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                    Switch(checked = missed, onCheckedChange = { missed = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NumberField("Kedvezmény", discount, { discount = it }, Modifier.weight(1f), suffix = "Ft")
                    TextFieldSimple("Dátum és idő", dateText, { dateText = it }, Modifier.weight(1f))
                }
                Text("Fizetési mód", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Bankkártya", "Készpénz", "Applikáció", "Utalvány").forEach { pm ->
                        FilterChip(selected = payment == pm, onClick = { payment = pm },
                            label = { Text(pm) })
                    }
                }
                TextFieldSimple("Megjegyzés", note, { note = it })
                OutlinedButton(
                    onClick = { locationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) },
                    Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.MyLocation, contentDescription = null)
                    Text(
                        "   " + when {
                            placeName.isNotBlank() -> "Helyszín: $placeName"
                            latitude != null -> "Helyszín rögzítve (GPS)"
                            else -> "Helyszín rögzítése GPS-sel (opcionális)"
                        }
                    )
                }
                if (identifyingStation) {
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(Modifier.height(18.dp))
                        Text("Benzinkút azonosítása internetről…",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    }
                }
                identifyMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                }
                stationCandidates.forEach { candidate ->
                    OutlinedButton(
                        onClick = {
                            station = candidate.displayName
                            identifyMessage = "Kiválasztott benzinkút: ${candidate.displayName}. Kézzel bármikor átírható."
                        },
                        Modifier.fillMaxWidth()
                    ) {
                        Text("⛽ ${candidate.displayName} • ${candidate.distanceM} m")
                    }
                }

                val duplicate = entries.any {
                    it.id != (editing?.id ?: -1L) && amountVal != null && totalVal != null &&
                        kotlin.math.abs(it.amount - amountVal) < 0.01 && it.totalFt == totalVal &&
                        kotlin.math.abs(it.timestamp - System.currentTimeMillis()) < 2 * 3600_000
                }
                if (duplicate) {
                    Text("⚠ Úgy tűnik, ez a tankolás már rögzítve van (azonos mennyiség és összeg).",
                        color = Attention, fontWeight = FontWeight.SemiBold)
                }

                val canSave = amountVal != null && amountVal > 0 && totalVal != null && totalVal > 0
                Button(
                    onClick = {
                        val ts = runCatching { dateFormat.parse(dateText)?.time }.getOrNull()
                            ?: System.currentTimeMillis()
                        val finalPrice = priceVal ?: if (amountVal != null && amountVal > 0)
                            totalVal!!.toDouble() / amountVal else 0.0
                        prefs.edit().clear().apply()
                        onSave(
                            FuelEntry(
                                id = editing?.id ?: 0,
                                vehicleId = vehicle.id,
                                timestamp = ts,
                                amount = amountVal ?: 0.0,
                                totalFt = totalVal ?: 0,
                                unitPriceFt = finalPrice,
                                odoKm = odoVal,
                                tripKm = parseUserDouble(trip),
                                boardConsumption = parseUserDouble(board),
                                fullTank = fullTank,
                                missedPrevious = missed,
                                station = station.trim(),
                                fuelType = fuelType.name,
                                discountFt = parseUserLong(discount) ?: 0,
                                paymentMethod = payment,
                                note = note.trim(),
                                pumpPhotoPath = pumpPhoto,
                                dashPhotoPath = dashPhoto,
                                receiptPhotoPath = receiptPhoto,
                                latitude = latitude,
                                longitude = longitude,
                                placeName = placeName
                            )
                        )
                    },
                    enabled = canSave,
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null)
                    Text("   Mentés", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
                if (!canSave) {
                    Text("A mentéshez mennyiség és végösszeg szükséges.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                }
            }
        }

        OutlinedButton(onClick = onCancel, Modifier.fillMaxWidth()) { Text("Mégse") }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun PhotoPreview(path: String?, modifier: Modifier = Modifier) {
    val bitmap = remember(path) {
        path?.let {
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                BitmapFactory.decodeFile(it, opts)
            }.getOrNull()
        }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Tankolási fénykép",
            contentScale = ContentScale.Crop,
            modifier = modifier.fillMaxWidth().height(150.dp)
        )
    }
}

private fun lastKnownLocation(context: Context): Pair<Double, Double>? {
    return try {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        for (p in providers) {
            @Suppress("MissingPermission")
            val loc = lm.getLastKnownLocation(p)
            if (loc != null) return loc.latitude to loc.longitude
        }
        null
    } catch (e: Exception) {
        null
    }
}

private fun reverseGeocode(context: Context, lat: Double, lon: Double): String {
    return try {
        @Suppress("DEPRECATION")
        val addresses = Geocoder(context, Locale("hu", "HU")).getFromLocation(lat, lon, 1)
        val a = addresses?.firstOrNull() ?: return ""
        listOfNotNull(a.locality, a.thoroughfare).joinToString(", ")
    } catch (e: Exception) {
        ""
    }
}
