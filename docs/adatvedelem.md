# Adatvédelmi tájékoztató – GIRAFFE Fuel

- Minden személyes adat (járművek, tankolások, költségek, fényképek,
  GPS-koordináták) kizárólag a felhasználó készülékén tárolódik, helyi
  SQLite (Room) adatbázisban és az alkalmazás belső tárhelyén.
- A fényképek szövegfelismerése offline, a készüléken futó ML Kit modellel
  történik; kép nem kerül külső szerverre.
- Az alkalmazás nem tartalmaz reklámot, követőkódot, analitikát, és nem kér
  regisztrációt.
- Engedélyek: kamera (csak fényképezéskor), helymeghatározás (csak a
  felhasználó kifejezett gombnyomására, egyszeri lekérés), internet (csak a
  GPS-alapú benzinkút-azonosításhoz). Nincs folyamatos háttér-helymeghatározás.
- Benzinkút-azonosításkor az aktuális GPS-koordináták elküldésre kerülnek az
  OpenStreetMap Nominatim (tartalékként Overpass) keresőjének, hogy az app
  megtalálja a közeli benzinkutakat. Ez csak a helyszín rögzítése gomb
  megnyomásakor történik; más adat (tankolás, fénykép, jármű) nem kerül
  elküldésre, és az azonosítás internet nélkül egyszerűen kimarad.
- Exportáláskor a felhasználó maga választja ki a mentés helyét
  (Storage Access Framework).
- Az összes tárolt adat a Beállításokban egy gombbal véglegesen törölhető.
- Nincs beégetett API-kulcs vagy jelszó a forráskódban.
