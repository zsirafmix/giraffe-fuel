# Működés részletesen – GIRAFFE Fuel

Ez a dokumentum a három kulcsmechanizmus belső működését írja le:
az OCR-adatkinyerést, a GPS-alapú benzinkút-azonosítást és a
fogyasztásszámítást.

## 1. OCR – szövegfelismerés és adatkinyerés

### Motor
- Google ML Kit Text Recognition, beépített (bundled) modellel:
  `com.google.mlkit:text-recognition:16.0.1`. Teljesen offline, a kép nem
  hagyja el a készüléket, modellletöltés nem kell.
- Belépési pont: `ocr/OcrEngine.kt`. Ha az első felismerés kevés számjegyet
  tartalmaz, második próbálkozás történik szürkeárnyalatos,
  kontrasztnövelt (hisztogram-nyújtott) képpel – a hétszegmenses kijelzők
  gyenge kontrasztja miatt.
- A felismert nyers szöveget a `domain/OcrParser.kt` dolgozza fel, tisztán
  (Android-függőség nélkül), ezért egységtesztelhető.

### Kút kijelzője / blokk (`parsePump`)
1. **Számok kinyerése**: a szövegből minden számjelöltet kivesz, kezelve az
   ezres elválasztókat (szóköz, pont) és a tizedesvesszőt/pontot
   (pl. `26 350`, `42,50`, `619.9`).
2. **Címkealapú azonosítás**: magyar és angol címkék alapján keresi a
   végösszeget („összesen”, „fizetendő”, „total”, „amount due”), a
   mennyiséget („liter”, „mennyiség”, „volume”, „L”) és az egységárat
   („ár”, „egységár”, „price”, „Ft/l”).
3. **Matematikai tartalékszabály**: címke nélküli kijelzőnél azt a
   számhármast keresi, amelyre mennyiség × egységár ≈ végösszeg
   (kis tűréssel). Így a puszta három számból is azonosítható, melyik melyik.
4. **Hiányzó érték számítása**: ha a három adatból csak kettő ismert, a
   harmadikat kiszámítja, és a `calculatedFields` listában jelöli – a
   felület figyelmeztet, hogy az érték számított, ellenőrizendő.
5. **Márka- és üzemanyag-felismerés**: ismert márkanevek listája alapján
   (MOL, Shell, OMV, Orlen, Lukoil, Auchan, Tesco, Avia, Eni/Agip, BP,
   Esso, Jet, Q8, Tamoil, Gulf, OIL!, Aral, Total, Circle K, Socar, Petrom,
   Rompetrol), illetve benzin/dízel/LPG/CNG kulcsszavak alapján.
6. **Alapelv**: hiányzó adatot az app soha nem talál ki. Ami nem ismerhető
   fel biztosan, az üres mezőként jelenik meg kézi kitöltésre.

### Műszerfal (`parseDashboard`)
- ODO, TRIP A/B, fedélzeti átlagfogyasztás és hatótáv felismerése címkék és
  értékformák alapján.
- ODO-tartalékszabály: a legnagyobb hihető 5–7 jegyű egész szám.
- A mentés előtti ellenőrző képernyő figyelmeztet, ha az ODO kisebb az
  előző rögzített állásnál.

### Ellenőrzések mentés előtt (`ui/NewFuel.kt`)
- Ár-eltérés: ha mennyiség × egységár több mint 2%-kal tér el a
  végösszegtől, figyelmeztetés.
- Duplikált tankolás: azonos mennyiség és végösszeg 2 órán belül.
- Mentés csak mennyiség és végösszeg megléte esetén, kizárólag a
  felhasználó gombnyomására.
- Piszkozat-automatamentés SharedPreferences-be (csak új tankolásnál),
  mentéskor törlődik.

## 2. GPS-alapú benzinkút-azonosítás

Kód: `domain/StationFinder.kt`, felületi bekötés: `ui/NewFuel.kt`
(`identifyStation`).

### Folyamat
1. A felhasználó megnyomja a „Helyszín rögzítése GPS-sel” gombot, és
   engedélyezi a helymeghatározást.
2. Egyszeri helylekérés történik (`LocationManager`, GPS, tartalékként
   hálózati szolgáltató). Nincs háttér-követés.
3. A koordináták alapján keresés indul az OpenStreetMap adataiban:
   - **Elsődleges: Nominatim** – `q=benzinkút`, ~1 km-es `viewbox`,
     `bounded=1`, `addressdetails=1`, `extratags=1`, limit 10.
     Csak `type=fuel` találatok számítanak.
   - **Tartalék: Overpass API** – `nwr["amenity"="fuel"](around:1000,lat,lon)`,
     `out center tags`. Akkor fut, ha a Nominatim hibázik vagy üres.
4. Névválasztás sorrendje: `name` → `brand` → `operator` → cím amenity
   mezője → „Benzinkút”. A cím városból, utcából és házszámból áll össze.
5. Távolság: Haversine-képlet a GPS-pont és a kút koordinátái között.
   Csak az 1 km-en belüli jelöltek maradnak, távolság szerint rendezve,
   duplikátumok kiszűrve.
6. **Automatikus kitöltés** csak akkor, ha a benzinkút-mező üres ÉS a
   legközelebbi jelölt ≤ 250 m. OCR-ből vagy kézzel származó nevet az app
   nem ír felül.
7. Minden jelölt gombként megjelenik („⛽ OMV – Veszprém, Budapest út 12 •
   120 m”), koppintással választható. A mező kézzel mindig átírható.
8. **Őszinte hibajelzés**: nincs találat 1 km-en belül → külön üzenet;
   hálózati hiba → külön üzenet internetellenőrzési javaslattal. Nevet az
   app egyik esetben sem talál ki.

### Technikai részletek
- `HttpURLConnection`, 8 s kapcsolódási és 10–20 s olvasási időkorlát,
  `User-Agent: GIRAFFE-Fuel/1.0.1`, `Accept-Language: hu`.
- JSON-feldolgozás `org.json`-nal (Android keretrendszer; tesztekben az
  `org.json:json` tesztfüggőség adja ugyanazt az API-t).
- API-kulcs nem kell; a Nominatim használati feltételeinek megfelelően a
  kérés csak felhasználói műveletre, alkalmanként történik.
- A koordinátákon kívül más adat nem kerül elküldésre.

### Korlátok
- Az azonosítás minősége az OpenStreetMap adatainak teljességétől függ.
- A GPS utolsó ismert pozíciója pontatlan lehet (pl. fedett helyen);
  ilyenkor a jelöltlista és a kézi bevitel segít.
- A 250 m-es automatikus kitöltési küszöb szándékosan óvatos: sűrű
  városi környezetben inkább a felhasználó választ a jelöltek közül.

## 3. Fogyasztásszámítás

Kód: `domain/Consumption.kt` (`ConsumptionCalculator`), tisztán,
egységtesztelve.

### Szakaszok (teletankolástól teletankolásig)
- A tankolások időrendben feldolgozódnak. Egy szakasz két egymást követő
  teletankolás között tart; a szakasz mennyisége a záró teletankolás és a
  köztes részleges tankolások összege, útja a két ODO-állás különbsége.
- A kezdő teletankolás mennyisége nem számít bele a szakaszba.
- Fogyasztás = szakaszmennyiség / szakaszút × 100 (l/100 km, elektromosnál
  kWh/100 km, CNG-nél kg/100 km).
- Ha egy szakaszban kimaradt tankolás van jelölve, a szakasz
  `uncertain` jelölést kap, és a felület jelzi a pontatlanságot.
- ODO nélküli tankolások a költségekbe beleszámítanak, de szakaszt nem
  zárnak.

### Összesítések
- **Átlagfogyasztás**: súlyozott átlag a szakaszokból
  (összes szakaszmennyiség / összes szakaszút).
- **Átlagos egységár**: súlyozott átlag (összes költség / összes mennyiség).
- **Költség/km**: összes költség / összes mért út.
- **Havi / előző havi / éves kiadás**: naptári időszakok alapján.
- **Benzinkút-összehasonlítás**: kutankénti átlagos egységár.
- **Tényleges vs. fedélzeti**: a rögzített fedélzeti átlagok és a számított
  fogyasztás eltérése.
- **Intelligens elemzések**: szabályalapú megjegyzések (legolcsóbb kút,
  fogyasztástrend, ártrend), kitalált adat nélkül – csak akkor jelennek
  meg, ha elég rögzített adat támasztja alá őket.

## 4. Demómód

- Külön, egyértelműen jelölt demójármű („Demó – Giraffe GT”, `isDemo=true`)
  8 mintatankolással, hogy a statisztikák azonnal kipróbálhatók legyenek.
- A demóadatok egy gombbal külön törölhetők, a valós adatokkal nem
  keverednek.
