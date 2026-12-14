# GIRAFFE Fuel

**Két fotó. Egy tankolás. Minden adat.**

Intelligens Android tankolásnapló: a benzinkút kijelzőjéről és a jármű
műszerfaláról készült két fénykép alapján offline szövegfelismeréssel rögzíti a
tankolást, kiszámítja a tényleges fogyasztást, nyilvántartja a költségeket, és
grafikus statisztikákat készít. A helyszín rögzítésekor GPS alapján,
internetről megpróbálja azonosítani a benzinkutat is.

| | |
|---|---|
| Csomagnév | `hu.giraffe.fuel` |
| Verzió | 1.0.1 (versionCode 2) |
| Minimum Android | 7.0 (API 24) |
| Cél Android | API 35 |
| Nyelv | magyar (angol nyelvi fájl előkészítve) |
| Mértékegységek | Ft, km, liter (kWh / kg), l/100 km |
| Regisztráció | nincs |
| Internet | csak az opcionális GPS-benzinkút-azonosításhoz |
| Reklám, követőkód | nincs |

## Tartalom

- [Mi ez és mire jó](#mi-ez-és-mire-jó)
- [Fő funkciók](#fő-funkciók)
- [Használat lépésről lépésre](#használat-lépésről-lépésre)
- [Képernyők](#képernyők)
- [Hogyan működik az OCR](#hogyan-működik-az-ocr-szövegfelismerés)
- [Hogyan működik a GPS-benzinkút-azonosítás](#hogyan-működik-a-gps-benzinkút-azonosítás)
- [Fogyasztásszámítás](#fogyasztásszámítás)
- [Engedélyek](#engedélyek)
- [Adatkezelés és adatvédelem](#adatkezelés-és-adatvédelem)
- [Technológia](#technológia)
- [Fordítás és telepítés](#fordítás-és-telepítés)
- [Tesztelés](#tesztelés)
- [Ismert korlátok](#ismert-korlátok)
- [Dokumentáció](#dokumentáció)
- [Licenc](#licenc)

## Mi ez és mire jó

A legtöbb tankolásnaplóban kézzel kell beírni a mennyiséget, az árat és a
kilométeróra-állást. A GIRAFFE Fuel ezt két fényképpel váltja ki:

1. lefotózod a **benzinkút kijelzőjét** (vagy a blokkot),
2. lefotózod a **műszerfalat**,
3. az app offline szövegfelismeréssel kiolvassa az adatokat,
4. te ellenőrzöd és jóváhagyod – mentés csak a jóváhagyásod után történik.

Ebből az app tényleges fogyasztást számol (teletankolástól teletankolásig),
költségstatisztikát vezet, összehasonlítja a benzinkutakat, és jelzi, ha
valami gyanús (pl. kisebb kilométeróra-állás, mint előzőleg, vagy nem stimmel
a mennyiség × ár = végösszeg).

Az alapfunkciókhoz **nem kell** regisztráció, előfizetés, fizetős API vagy
internetkapcsolat. Minden adat a készüléken marad.

## Fő funkciók

### Rögzítés
- **Kétfotós varázsló** – CameraX kamera segédkerettel, Google ML Kit offline
  OCR (beépített modell, letöltés nélkül).
- **Blokk/számla fotózása** – helyettesítheti a kút kijelzőjét.
- **Galériából választás** és **teljesen kézi adatbevitel** is elérhető.
- **Matematikai ellenőrzés** – mennyiség × egységár ≈ végösszeg; ha a három
  adatból csak kettő ismerhető fel, a harmadikat kiszámítja és jelöli.
  2%-nál nagyobb eltérésnél figyelmeztet.
- **Figyelmeztetések** – kisebb ODO-állás az előzőnél, valószínű duplikált
  tankolás (azonos mennyiség és összeg 2 órán belül), kimaradt tankolás
  jelölése.
- **Piszkozat-automatamentés** – váratlan bezáráskor a félig kitöltött űrlap
  megmarad.
- **GPS-benzinkút-azonosítás** – lásd lentebb részletesen.

### Járművek
- **Korlátlan számú jármű**, járművenként külön napló és statisztika.
- Üzemanyagtípusok: benzin, dízel, hibrid, plug-in hibrid, elektromos
  (kWh), LPG, CNG (kg), egyéb.
- Járműadatok: név, márka, modell, évjárat, rendszám, tankméret, induló
  kilométeróra-állás, gyári fogyasztás, megjegyzés.

### Elemzés
- **Műszerfal-főképernyő** – átlagfogyasztás körműszerrel, kilométeróra-állás,
  költség/km, havi / előző havi / éves kiadás, utolsó ár és tankolás,
  fogyasztási trend, szabályalapú intelligens elemzések (pl. legolcsóbb kút,
  fogyasztásváltozás).
- **Statisztikák** – fogyasztás-, üzemanyagár- és havi költséggrafikonok,
  benzinkutak átlagár-összehasonlítása, tényleges vs. fedélzeti fogyasztás;
  időszakszűrők: 30 nap / hónap / év / összes.
- **Kereshető tankolásnapló** – keresés benzinkút, megjegyzés és dátum
  alapján, szerkesztéssel és törléssel, szakaszonkénti fogyasztással.

### Egyéb
- **Szerviz- és költségnapló** – olaj-/szűrő-/gumicsere, javítás, alkatrész,
  műszaki vizsga, biztosítás, matrica, parkolás, autómosás, adó, egyéb.
- **Útiköltség-kalkulátor** – mért fogyasztás és utolsó ár alapján.
- **Export** – CSV és JSON biztonsági mentés a Storage Access Frameworkön át
  (a mentés helyét te választod ki).
- **Demómód** – külön jelölt demójármű („Demó – Giraffe GT") 8 minta-
  tankolással; a demóadatok külön törölhetők, nem keverednek a valós adatokkal.
- **Sötét / világos / rendszer téma**, prémium sötét autós arculat
  (grafit, energiazöld, figyelem-narancs), nagy digitális számok.

## Használat lépésről lépésre

1. **Első indításkor** adj hozzá egy járművet, vagy töltsd be a demóadatokat
   a kipróbáláshoz.
2. **Új tankolás**: koppints az „Új tankolás" gombra.
3. **01 • Kút kijelzője**: fotózd le a kijelzőt úgy, hogy a mennyiség,
   végösszeg és egységár a keretben legyen – vagy fotózd a blokkot, válassz
   képet a galériából, vagy lépj tovább kézi bevitelre.
4. **02 • Műszerfal**: fotózd le a kilométeróra-állást.
5. **Ellenőrzés és mentés**: a felismert adatok szerkeszthető mezőkben
   jelennek meg. Itt adhatod meg a benzinkút nevét, üzemanyagtípust,
   teletankolás/kimaradt tankolás jelölést, kedvezményt, dátumot, fizetési
   módot és megjegyzést. A „Helyszín rögzítése GPS-sel" gombbal rögzítheted
   a koordinátákat, és az app megpróbálja azonosítani a benzinkutat.
6. **Mentés** csak a gomb megnyomására történik; mennyiség és végösszeg
   nélkül nem ment.

> ⚠ Csak álló járműben és a benzinkút biztonsági szabályait betartva
> fényképezz! Ezt az app a kamera képernyőjén is jelzi.

## Képernyők

Az alsó navigáció öt pontból áll:

| Képernyő | Tartalom |
|---|---|
| **Áttekintés** | járműválasztó, átlagfogyasztás-körműszer, ODO, költség/km, havi/éves kiadás, utolsó ár és tankolás, trend, elemzések, nagy „Új tankolás" gomb |
| **Tankolások** | kereshető előzménylista, szerkesztés/törlés, szakaszonkénti fogyasztás |
| **Új tankolás** | kétfotós varázsló (kút kijelzője → műszerfal → ellenőrzés) |
| **Statisztikák** | időszakszűrők, grafikonok, benzinkút-összehasonlítás, tényleges vs. fedélzeti fogyasztás |
| **Menü** | járműkezelés, szerviznapló, útiköltség-kalkulátor, export, téma, demóadatok, összes adat törlése |

A dizájn részletei: [docs/dizajn.md](docs/dizajn.md).

## Hogyan működik az OCR (szövegfelismerés)

- Motor: **Google ML Kit Text Recognition**, beépített (bundled) modellel –
  teljesen offline, a kép nem hagyja el a készüléket.
- Ha az első felismerés kevés számjegyet ad, az app szürkeárnyalatos,
  kontrasztnövelt változattal újrapróbálkozik.
- **Kút kijelzője / blokk** (`OcrParser.parsePump`):
  - címke alapján keresi a végösszeget, mennyiséget és egységárat
    (magyar és angol címkék: „összesen", „total", „liter", „ár" stb.);
  - címke nélküli kijelzőnél a matematikai hármas alapján azonosít:
    azt a három számot keresi, ahol mennyiség × egységár ≈ végösszeg;
  - kezeli az ezres elválasztókat és a tizedesvesszőt/pontot;
  - felismeri a gyakori márkákat (MOL, Shell, OMV, Orlen, Lukoil, Auchan,
    Tesco, Avia, Eni/Agip, BP, Esso, Jet, Q8, Tamoil, Gulf, OIL!, Aral,
    Total, Circle K, Socar, Petrom, Rompetrol) és az üzemanyagtípust;
  - **hiányzó adatot soha nem talál ki** – az ismeretlen mező üres marad,
    a számított értéket jelöli.
- **Műszerfal** (`OcrParser.parseDashboard`): ODO, TRIP, fedélzeti átlag-
  fogyasztás és hatótáv felismerése; ODO-tartalékszabályként a legnagyobb
  hihető 5–7 jegyű egész számot veszi.
- A felismert adatok minden esetben szerkeszthetők mentés előtt.

Részletes működésleírás: [docs/mukodes.md](docs/mukodes.md).

## Hogyan működik a GPS-benzinkút-azonosítás

1. A „Helyszín rögzítése GPS-sel" gomb megnyomására az app egyszeri
   helymeghatározást kér (nincs háttér-követés).
2. A koordináták alapján internetről megkeresi a közeli benzinkutakat:
   - elsődleges forrás: **OpenStreetMap Nominatim** kereső (~1 km-es doboz),
   - tartalék: **OpenStreetMap Overpass API** (`amenity=fuel`, 1 km sugár).
   API-kulcs nem kell, fizetős szolgáltatás nincs.
3. A találatokat távolság szerint rendezi (Haversine-képlet), és csak az
   1 km-en belüli kutakat mutatja.
4. Ha a legközelebbi kút **250 méteren belül** van és a benzinkút-mező üres,
   a név címmel együtt automatikusan kitöltődik, pl.
   „OMV – Veszprém, Budapest út 12". Az OCR által felismert vagy kézzel írt
   nevet soha nem írja felül.
5. Több jelölt közül koppintással választhatsz; a név kézzel mindig
   felülírható.
6. Ha nincs találat, vagy nincs internet, az app őszintén jelzi – nevet nem
   talál ki, a kézi bevitel marad.

A koordináták csak az azonosítás pillanatában kerülnek elküldésre az
OpenStreetMap felé; más adat (tankolás, fénykép, jármű) nem. Részletek:
[docs/adatvedelem.md](docs/adatvedelem.md) és [docs/mukodes.md](docs/mukodes.md).

## Fogyasztásszámítás

- **Teletankolástól teletankolásig**: egy szakasz a két teletankolás közötti
  összes betankolt mennyiséget és megtett utat tartalmazza, a köztes
  részleges tankolásokkal együtt.
- A kezdő teletankolás mennyisége nem számít bele (az az előző időszak
  fogyasztása).
- Az első tankolásnál nincs kitalált fogyasztás – fogyasztás csak a második
  teletankolástól számolható.
- Kimaradt tankolás jelölése esetén a szakasz bizonytalanként jelölődik.
- Átlagfogyasztás és átlagos egységár súlyozott átlag; költség/km, havi és
  éves költségek a rögzített tankolásokból számolódnak.

## Engedélyek

| Engedély | Mire kell | Mikor |
|---|---|---|
| `CAMERA` | kút kijelzőjének és műszerfalnak a fotózása | csak fényképezéskor |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` | helyszín rögzítése és benzinkút-azonosítás | csak gombnyomásra, egyszeri lekérés |
| `INTERNET` | benzinkút-keresés az OpenStreetMap adataiban | csak azonosításkor |

Nincs folyamatos háttér-helymeghatározás, nincs analitika, nincs reklám.

## Adatkezelés és adatvédelem

- Minden adat (járművek, tankolások, költségek, fényképek, GPS-koordináták)
  a készüléken tárolódik, helyi SQLite (Room) adatbázisban és az app belső
  tárhelyén.
- A fényképek szövegfelismerése offline történik; kép nem kerül külső
  szerverre.
- Egyetlen kivétel a GPS-benzinkút-azonosítás: ilyenkor az aktuális
  koordináták elküldésre kerülnek az OpenStreetMap Nominatim/Overpass
  keresőjének. Ez csak gombnyomásra történik.
- Exportáláskor a mentés helyét te választod ki.
- Az összes adat a Menüben egy gombbal véglegesen törölhető.
- Nincs beégetett API-kulcs vagy jelszó a forráskódban.

Teljes tájékoztató: [docs/adatvedelem.md](docs/adatvedelem.md).

## Technológia

- **Kotlin, Jetpack Compose, Material 3, MVVM**
- **Room / SQLite** (séma exportálva: `app/schemas/`), Kotlin Coroutines + Flow
- **CameraX** kamera, **Google ML Kit** offline szövegfelismerés
- Benzinkút-keresés: `HttpURLConnection` + `org.json`, OpenStreetMap
  Nominatim/Overpass
- Csomagnév: `hu.giraffe.fuel`, minSdk 24, targetSdk/compileSdk 35,
  build-tools 35.0.0, JDK 17

Architektúra: [docs/architektura.md](docs/architektura.md) ·
Adatmodell: [docs/adatmodell.md](docs/adatmodell.md)

## Fordítás és telepítés

Követelmény: JDK 17, Android SDK (platform 35, build-tools 35.0.0).

```bash
git clone https://github.com/zsirafmix/giraffe-fuel.git
cd giraffe-fuel
./gradlew testDebugUnitTest   # egységtesztek
./gradlew assembleDebug       # telepíthető APK (debug aláírással)
./gradlew bundleRelease       # AAB kiadáshoz (saját aláírókulcs szükséges)
```

- Az APK helye: `app/build/outputs/apk/debug/app-debug.apk`
- Az AAB helye: `app/build/outputs/bundle/release/app-release.aab`
- Telepítés telefonra: másold át az APK-t, és engedélyezd az ismeretlen
  forrásból való telepítést, ha a rendszer kéri.
- A `local.properties` fájlban add meg az SDK elérési útját
  (`sdk.dir=...`) – ez a fájl gitignore-olt, nem része a repónak.
- GitHub Actions workflow (`.github/workflows/android.yml`) minden pushnál
  futtatja a teszteket és buildel.

Fejlesztői útmutató: [docs/fejlesztoi-utmutato.md](docs/fejlesztoi-utmutato.md).

### Kiadási aláírás

Az éles aláírókulcsot **soha** ne tedd a forráskódba. Hozz létre saját
keystore-t (`keytool -genkeypair ...`), és a `keystore.properties` fájlban
(gitignore-olt) add meg az elérést, vagy használd a Play App Signingot.
A repóban lévő AAB aláíratlan; Play-kiadáshoz saját kulcs kell.

## Tesztelés

18 egységteszt, három csoportban:

| Tesztosztály | Darab | Mit ellenőriz |
|---|---|---|
| `ConsumptionTest` | 7 | teletank-szakaszok, részleges tankolások, súlyozott átlagok, kimaradt tankolás |
| `OcrParserTest` | 6 | kijelző/blokk és műszerfal szövegének feldolgozása, számított értékek |
| `StationFinderTest` | 5 | Nominatim/Overpass válaszfeldolgozás, távolságszámítás, címösszeállítás |

Futtatás: `./gradlew testDebugUnitTest`

## Ismert korlátok

- A hétszegmenses/LED kijelzők felismerése fényviszonyoktól és tükröződéstől
  függ; a felismert adatok mindig szerkeszthetők, hiányzó adatot az app
  soha nem talál ki. Valós kijelzőfotókon a finomhangolás még hátravan.
- A benzinkút-azonosítás az OpenStreetMap adatainak teljességétől függ;
  hiányzó vagy pontatlan OSM-adat esetén nincs/rossz találat – ilyenkor a
  kézi bevitel a megoldás.
- Az angol felület még nem teljes (nyelvi fájl előkészítve, a felület
  szövegei magyarul vannak beégetve).
- XLSX/PDF export, emlékeztetők, térkép, biometrikus zár és felhőszinkron:
  következő ütemek. Lásd: [docs/utemterv.md](docs/utemterv.md).

## Dokumentáció

| Dokumentum | Tartalom |
|---|---|
| [CHANGELOG.md](CHANGELOG.md) | verziónkénti változások |
| [docs/mukodes.md](docs/mukodes.md) | OCR, GPS-azonosítás, fogyasztásszámítás részletes működése |
| [docs/architektura.md](docs/architektura.md) | csomagszerkezet, MVVM, adatáramlás, függőségek |
| [docs/adatmodell.md](docs/adatmodell.md) | adatbázis-táblák és mezők |
| [docs/fejlesztoi-utmutato.md](docs/fejlesztoi-utmutato.md) | környezet, build, kiadás, közreműködés |
| [docs/dizajn.md](docs/dizajn.md) | arculat és dizájnterv |
| [docs/adatvedelem.md](docs/adatvedelem.md) | adatvédelmi tájékoztató |
| [docs/utemterv.md](docs/utemterv.md) | ütemterv és következő lépések |

## Licenc

Magánhasználatra készült projekt. A benzinkút-adatok forrása az
OpenStreetMap közössége (© OpenStreetMap contributors, ODbL).
