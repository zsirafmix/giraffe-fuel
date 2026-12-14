# Adatmodell – GIRAFFE Fuel

Helyi SQLite adatbázis Roommal. A séma exportja: `app/schemas/`
(`hu.giraffe.fuel.data.FuelDatabase/1.json`). Minden adat a készüléken marad.

## Táblák

### `vehicles` – járművek

| Mező | Típus | Leírás |
|---|---|---|
| `id` | Long, PK, autoincrement | azonosító |
| `name` | String | megjelenő név (kötelező) |
| `make` | String | márka |
| `model` | String | modell |
| `year` | Int? | évjárat |
| `plate` | String | rendszám |
| `fuelType` | String | `FuelType` enum neve |
| `tankSize` | Double? | tankméret (L / kWh / kg) |
| `startOdoKm` | Long? | induló kilométeróra-állás |
| `factoryConsumption` | Double? | gyári fogyasztás |
| `note` | String | megjegyzés |
| `isDemo` | Boolean | demójármű jelölése |
| `createdAt` | Long | létrehozás időbélyege (epoch ms) |

### `fuel_entries` – tankolások

Idegen kulcs: `vehicleId` → `vehicles.id`, `ON DELETE CASCADE`.
Indexek: `vehicleId`, `timestamp`.

| Mező | Típus | Leírás |
|---|---|---|
| `id` | Long, PK, autoincrement | azonosító |
| `vehicleId` | Long, FK | melyik járműhöz tartozik |
| `timestamp` | Long | tankolás időpontja (epoch ms) |
| `amount` | Double | mennyiség (L, elektromosnál kWh, CNG-nél kg) |
| `totalFt` | Long | fizetett végösszeg Ft-ban (egész, pénzhiba ellen) |
| `unitPriceFt` | Double | egységár Ft/egység |
| `odoKm` | Long? | kilométeróra-állás (ODO) |
| `tripKm` | Double? | napi számláló (TRIP) |
| `boardConsumption` | Double? | fedélzeti számítógép átlagfogyasztása |
| `fullTank` | Boolean | teletankolás volt-e |
| `missedPrevious` | Boolean | kimaradt előző tankolás (fogyasztás bizonytalan) |
| `station` | String | benzinkút neve (OCR / GPS-azonosítás / kézi) |
| `fuelType` | String | tankolt üzemanyag típusa |
| `discountFt` | Long | kedvezmény Ft-ban |
| `paymentMethod` | String | fizetési mód (bankkártya, készpénz, applikáció, utalvány) |
| `note` | String | megjegyzés |
| `pumpPhotoPath` | String? | kút kijelzőjéről készült fotó elérési útja |
| `dashPhotoPath` | String? | műszerfalfotó elérési útja |
| `receiptPhotoPath` | String? | blokkfotó elérési útja |
| `latitude` / `longitude` | Double? | GPS-koordináták (opcionális) |
| `placeName` | String | helynév (település, utca) |

### `service_entries` – szerviz- és költségnapló

Idegen kulcs: `vehicleId` → `vehicles.id`, `ON DELETE CASCADE`.
Indexek: `vehicleId`, `timestamp`.

| Mező | Típus | Leírás |
|---|---|---|
| `id` | Long, PK, autoincrement | azonosító |
| `vehicleId` | Long, FK | melyik járműhöz tartozik |
| `timestamp` | Long | időpont (epoch ms) |
| `category` | String | kategória (lásd lent) |
| `title` | String | megnevezés |
| `costFt` | Long | költség Ft-ban |
| `odoKm` | Long? | kilométeróra-állás |
| `note` | String | megjegyzés |

Kategóriák: Olajcsere, Szűrőcsere, Gumicsere, Javítás, Alkatrész, Műszaki
vizsga, Kötelező biztosítás, Casco, Autópálya-matrica, Parkolás, Autómosás,
Adó, Egyéb.

## Üzemanyagtípusok (`FuelType`)

| Érték | Megjelenő név | Egység |
|---|---|---|
| `PETROL` | Benzin | L |
| `DIESEL` | Dízel | L |
| `HYBRID` | Hibrid (benzin) | L |
| `PHEV` | Plug-in hibrid | L |
| `ELECTRIC` | Elektromos | kWh |
| `LPG` | LPG | L |
| `CNG` | CNG | kg |
| `OTHER` | Egyéb | L |

## Egyéb tárolás

- **Fényképek**: az app belső tárhelyén (`filesDir/photos`), az adatbázis
  csak elérési utat tárol.
- **Piszkozat**: SharedPreferences (`giraffe-fuel-draft`), csak új tankolás
  közben, mentéskor törlődik.
- **Beállítások**: téma és kiválasztott jármű SharedPreferences-ben.
- **Export**: CSV (pontosvesszővel tagolt, magyar Excelhez) és JSON,
  Storage Access Frameworkkel a felhasználó által választott helyre.

## Migráció

Az adatbázis jelenleg 1-es verziójú. Sémamódosításkor Room-migrációt kell
írni, és a sémaexportot frissíteni (`app/schemas/`); destruktív migráció
éles adatokon nem elfogadható.
