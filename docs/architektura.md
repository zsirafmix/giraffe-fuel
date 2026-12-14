# Architektúra – GIRAFFE Fuel

Natív Android alkalmazás Kotlinban, Jetpack Compose felülettel, MVVM
szerkezetben. Nincs webes burkoló, nincs kötelező backend.

## Csomagszerkezet

```
hu.giraffe.fuel
├── MainActivity.kt          – belépési pont, Compose gyökér
├── data/
│   ├── Entities.kt          – Room entitások (Vehicle, FuelEntry, ServiceEntry), FuelType
│   └── Database.kt          – Room adatbázis és DAO-k
├── domain/
│   ├── Consumption.kt       – fogyasztás- és statisztikaszámítás (tiszta Kotlin)
│   ├── OcrParser.kt         – OCR-szöveg feldolgozása (tiszta Kotlin)
│   └── StationFinder.kt     – GPS-benzinkút-keresés OpenStreetMap alapján
├── ocr/
│   └── OcrEngine.kt         – ML Kit szövegfelismerés, kép-előfeldolgozás
└── ui/
    ├── App.kt               – navigáció, alsó menüsor
    ├── Dashboard.kt         – Áttekintés képernyő
    ├── NewFuel.kt           – kétfotós rögzítési varázsló, ellenőrzés, GPS-azonosítás
    ├── HistoryStats.kt      – tankolásnapló és statisztikák
    ├── MenuScreens.kt       – járműkezelés, szerviznapló, kalkulátor, beállítások, export
    ├── Camera.kt            – CameraX kamera segédkerettel
    ├── Components.kt        – közös UI-elemek (kártyák, mezők, grafikonok)
    ├── Format.kt            – szám- és dátumformázás (magyar)
    ├── Theme.kt             – Material 3 téma (sötét/világos/rendszer)
    └── FuelViewModel.kt     – állapotkezelés, export (CSV/JSON), demóadatok
```

## Rétegek és adatáramlás

```
Compose képernyők  ←→  FuelViewModel (StateFlow)  ←→  Room DAO-k (Flow)
                              ↑
        domain (Consumption, OcrParser, StationFinder) + ocr (OcrEngine)
```

- **UI réteg**: Jetpack Compose + Material 3. A képernyők állapotot a
  ViewModel `StateFlow`-jaiból kapnak, eseményeket függvényhívással küldenek.
- **ViewModel** (`FuelViewModel`, AndroidViewModel): járműválasztás,
  téma, mentés/törlés, demóadatok, CSV/JSON export összeállítása.
- **Adatréteg**: Room (SQLite), `Flow`-alapú lekérdezésekkel, így a felület
  automatikusan frissül mentés után. A séma verziókezelve exportálódik az
  `app/schemas/` mappába.
- **Domain réteg**: Android-függőség nélküli, egységtesztelhető logika
  (fogyasztásszámítás, OCR-szövegfeldolgozás). A `StationFinder` hálózati
  hívást végez, de a válaszfeldolgozás külön, tesztelhető függvényekben van.
- **OCR**: ML Kit beépített modellel, offline. A kamera CameraX-szel készül,
  a fényképek az app belső tárhelyén (`filesDir/photos`) tárolódnak, az
  adatbázis csak az elérési utat őrzi.

## Állapot- és adatkezelési döntések

- Pénzösszegek egész forintban (`Long`), hogy ne legyen lebegőpontos
  pénzhiba; mennyiségek és árak `Double`.
- A piszkozat (félig kitöltött tankolási űrlap) SharedPreferences-be
  mentődik automatikusan, sikeres mentéskor törlődik.
- Téma és kiválasztott jármű SharedPreferences-ben marad meg.
- Export Storage Access Frameworkkel: a fájl helyét a felhasználó választja,
  az app nem kér tárhelyengedélyt.
- Fényképek csak az app belső tárhelyén vannak; törléskor a rekorddal
  együtt kezelendők.

## Függőségek

| Függőség | Verzió | Mire |
|---|---|---|
| Kotlin + Compose plugin | (Gradle katalógus nélkül, build.gradle.kts) | nyelv és UI |
| Compose BOM | 2024.12.01 | Compose, Material 3, ikonok |
| Activity Compose | 1.9.3 | Compose hosztolás |
| Lifecycle ViewModel/Runtime Compose | 2.8.7 | MVVM állapot |
| Room (+ KSP fordító) | 2.6.1 | helyi adatbázis |
| CameraX | 1.4.1 | kamera |
| ML Kit Text Recognition | 16.0.1 | offline OCR, beépített modell |
| Kotlinx Coroutines Android | 1.9.0 | aszinkron műveletek |
| JUnit / org.json | 4.13.2 / 20240303 | egységtesztek |

Fizetős API, analitika és reklám-SDK nincs a projektben.

## Build-konfiguráció

- `applicationId = hu.giraffe.fuel`, `minSdk = 24`, `targetSdk = 35`,
  `compileSdk = 35`, build-tools 35.0.0, JDK 17, JVM target 17.
- Release build: minify jelenleg kikapcsolva (`isMinifyEnabled = false`),
  ProGuard-szabályok előkészítve (`app/proguard-rules.pro`).
- Aláírás: a repóban nincs kulcs; debug APK debug kulccsal készül, az AAB
  aláíratlan – kiadáshoz saját keystore / Play App Signing szükséges.
- CI: `.github/workflows/android.yml` – tesztek és debug build minden
  pushnál.

## Tesztstratégia

- A domain logika tiszta Kotlin, Android nélkül futtatható JVM-tesztekkel:
  `ConsumptionTest` (7), `OcrParserTest` (6), `StationFinderTest` (5).
- A hálózati válaszfeldolgozás rögzített, valós szerkezetű minta-JSON-okkal
  tesztelt; élő hálózati hívás tesztben nincs.
- Készülékes (instrumentált) tesztek és OCR-mezőteszt valós fotókkal:
  következő lépés.
