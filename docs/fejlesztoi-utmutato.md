# Fejlesztői útmutató – GIRAFFE Fuel

## Környezet

- JDK 17
- Android SDK: platform 35, build-tools 35.0.0
- Gradle wrapper a repóban (`gradlew`, Gradle 8.9) – külön Gradle nem kell
- Android Studio (opcionális, parancssorból is minden megy)

A `local.properties` fájlba írd be az SDK elérési útját:

```properties
sdk.dir=/home/felhasznalo/Android/Sdk
```

Ez a fájl gitignore-olt, nem kerül a repóba.

## Gyakori parancsok

```bash
./gradlew testDebugUnitTest   # egységtesztek (18 teszt)
./gradlew assembleDebug       # debug APK
./gradlew bundleRelease       # release AAB (aláíratlan)
./gradlew assembleRelease     # release APK (aláíratlan)
```

Kimenetek:
- APK: `app/build/outputs/apk/debug/app-debug.apk`
- AAB: `app/build/outputs/bundle/release/app-release.aab`

Telepítés csatlakoztatott készülékre:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Projektstruktúra

Lásd: [architektura.md](architektura.md). Röviden: `data/` (Room),
`domain/` (tiszta logika), `ocr/` (ML Kit), `ui/` (Compose képernyők).

## Fejlesztési elvek

1. **Hiányzó adatot az app soha nem talál ki.** OCR- és GPS-azonosításnál
   is: ami nem biztos, az üres mező vagy jelöltlista, őszinte üzenettel.
2. **Mentés csak felhasználói jóváhagyással.** A felismert adatok mindig
   szerkeszthetők mentés előtt.
3. **Offline alapműködés.** Internet csak az opcionális
   benzinkút-azonosításhoz kell; minden más működik kapcsolat nélkül.
4. **Nincs követés.** Analitika, reklám, regisztráció nem kerülhet be.
5. **Domain logika tisztán, tesztelve.** Új számítás vagy feldolgozás
   Android-függőség nélkül, egységteszttel kerül be.
6. **Pénz egész forintban** (`Long`), mennyiség és ár `Double`.
7. **Titok nem kerül a repóba**: aláírókulcs, `local.properties`,
   `keystore.properties`, jelszavak gitignore-oltak.

## Új funkció hozzáadása

1. Ha számítás/feldolgozás: `domain/` csomagba, tiszta Kotlinban, teszttel
   az `app/src/test/` alatt.
2. Ha adat: entitás módosítása `data/Entities.kt`-ban, Room-migráció,
   sémaexport frissítése, [adatmodell.md](adatmodell.md) frissítése.
3. Ha felület: Compose képernyő `ui/` alatt, állapot a `FuelViewModel`-ből.
4. Dokumentáció: README és a megfelelő `docs/` oldal frissítése,
   [CHANGELOG.md](../CHANGELOG.md) bejegyzés.

## Verziózás és kiadás

- Verzió: `app/build.gradle.kts` → `versionCode` (minden kiadásnál +1) és
  `versionName` (szemantikus: fő.minor.patch).
- Kiadás előtt: tesztek zöldben, CHANGELOG frissítve, APK telepítve és
  kipróbálva valódi készüléken.
- Kiadási fájlnevek: `GIRAFFE-Fuel-android-vX.Y.Z.apk` / `.aab`, mellé
  SHA-256 ellenőrző összeg.
- **Aláírás**: saját keystore szükséges. Létrehozás:

```bash
keytool -genkeypair -v -keystore giraffe-fuel.keystore \
  -alias giraffe-fuel -keyalg RSA -keysize 2048 -validity 10000
```

  A keystore-t és jelszavát biztonságos helyen őrizd, a repóba soha ne
  kerüljön. Play-kiadáshoz a Play App Signing is használható.
- A debug APK debug kulccsal aláírt, tesztelésre alkalmas; frissítéskor
  ugyanazzal a kulccsal aláírt APK írja felül, az adatok megmaradnak.

## CI

`.github/workflows/android.yml`: minden pushnál és pull requestnél
lefutnak az egységtesztek és a debug build. A workflow nem használ
titkokat, aláírt kiadást nem készít.

## Ismert fejlesztői korlátok

- Instrumentált (készülékes) tesztek még nincsenek; az OCR valós
  kijelzőfotókon történő finomhangolása hátravan.
- Az angol lokalizáció részleges: `values-en/strings.xml` előkészítve, de a
  felület szövegei nagyrészt magyarul beégetettek.
- Release minify kikapcsolva; bekapcsoláskor a ProGuard-szabályokat
  ellenőrizni kell (ML Kit, Room).
