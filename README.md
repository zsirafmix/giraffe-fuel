# GIRAFFE Fuel

**Két fotó. Egy tankolás. Minden adat.**

Intelligens Android tankolásnapló: a benzinkút kijelzőjéről és a jármű
műszerfaláról készült két fénykép alapján offline szövegfelismeréssel rögzíti a
tankolást, kiszámítja a tényleges fogyasztást, nyilvántartja a költségeket, és
grafikus statisztikákat készít.

## Főbb funkciók (1.0.0)

- **Kétfotós rögzítés** – CameraX kamera segédkerettel, Google ML Kit offline
  OCR (beépített modell), galériából választás és kézi adatbevitel is.
- **Matematikai ellenőrzés** – mennyiség × egységár ≈ végösszeg; ha a három
  adatból csak kettő ismerhető fel, a harmadikat kiszámítja és jelöli.
- **Blokk/számla fotózása** – helyettesítheti a kút kijelzőjét.
- **Korlátlan jármű** – benzin, dízel, hibrid, plug-in hibrid, elektromos,
  LPG, CNG; járművenként külön napló és statisztika.
- **Tényleges fogyasztás** – teletankolástól teletankolásig, a köztes
  részleges tankolásokkal együtt; kimaradt tankolás jelölhető.
- **Műszerfal-főképernyő** – körműszer, havi/éves kiadás, költség/km,
  fogyasztási trend, intelligens elemzések.
- **Statisztikák** – fogyasztás, üzemanyagár, havi költségek, benzinkutak
  összehasonlítása, tényleges vs. fedélzeti fogyasztás.
- **Szerviz- és költségnapló**, **útiköltség-kalkulátor**.
- **Export** – CSV és JSON biztonsági mentés a Storage Access Frameworkön át.
- **GPS (opcionális)** – csak gombnyomásra, nincs háttér-helymeghatározás.
- **Demómód** – külön jelölt demójármű mintaadatokkal.
- Sötét/világos/rendszer téma, magyar felület (angol nyelvi fájl előkészítve).

## Adatvédelem

Minden adat és fénykép a készüléken marad. Nincs regisztráció, reklám,
követőkód vagy kötelező internetkapcsolat. Részletek: [docs/adatvedelem.md](docs/adatvedelem.md).

## Technológia

- Kotlin, Jetpack Compose, Material 3, MVVM
- Room / SQLite, Kotlin Coroutines + Flow
- CameraX, Google ML Kit Text Recognition (offline)
- Csomagnév: `hu.giraffe.fuel`, minSdk 24 (Android 7.0), targetSdk 35

## Fordítás és telepítés

Követelmény: JDK 17, Android SDK (platform 35, build-tools 35).

```bash
./gradlew testDebugUnitTest   # egységtesztek
./gradlew assembleDebug       # telepíthető APK (debug aláírással)
./gradlew bundleRelease       # AAB kiadáshoz (saját aláírókulcs szükséges)
```

Az APK helye: `app/build/outputs/apk/debug/app-debug.apk`.

### Kiadási aláírás

Az éles aláírókulcsot **soha** ne tedd a forráskódba. Hozz létre saját
keystore-t (`keytool -genkeypair ...`), és a `keystore.properties` fájlban
(gitignore-olt) add meg az elérést, vagy használd a Play App Signingot.

## Ismert korlátok

- A hétszegmenses/LED kijelzők felismerése fényviszonyoktól függ; a felismert
  adatok mindig szerkeszthetők, hiányzó adatot az app soha nem talál ki.
- XLSX/PDF export, emlékeztetők, térkép és felhőszinkron: következő ütem.
  Lásd: [docs/utemterv.md](docs/utemterv.md).

## Licenc

Magánhasználatra készült projekt.
