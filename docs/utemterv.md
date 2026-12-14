# Ütemterv – GIRAFFE Fuel

## 1. ütem – kész (1.0.0, 2026-12-14)

- Járműkezelés korlátlan számú járművel.
- Kétfotós tankolásrögzítés: CameraX kamera, ML Kit offline OCR,
  galéria és kézi bevitel.
- Matematikai ellenőrzés, hiányzó érték számítása és jelölése.
- Room adatbázis, MVVM, piszkozat-automatamentés.
- Tényleges fogyasztás teletankolástól teletankolásig.
- Főképernyő körműszerrel, trenddel, elemzésekkel.
- Kereshető tankolásnapló, statisztikák grafikonokkal.

## 2. ütem – részben kész

Kész:
- Blokk/számla felismerése a kút kijelzője helyett.
- GPS-rögzítés és **GPS-alapú benzinkút-azonosítás internetről**
  (OpenStreetMap Nominatim/Overpass) – 1.0.1.
- Szerviz- és költségnapló.
- Intelligens, szabályalapú elemzések.
- Útiköltség-kalkulátor.
- CSV/JSON export.
- Demómód, sötét/világos/rendszer téma.

Következő:
- XLSX- és PDF-riport (járműadatok, időszakstatisztika, táblázatok,
  grafikonok).
- Emlékeztetők dátum és kilométeróra-állás alapján, helyi értesítéssel.
- Benzinkúttérkép OpenStreetMap alapon, a rögzített tankolások helyeivel.
- Biometrikus/PIN alkalmazászár.
- Járműspecifikus kijelzősablonok kézi területkijelöléssel az OCR-hez.
- Teljes angol lokalizáció.
- OCR finomhangolása valós kijelző- és műszerfalfotók alapján.

## 3. ütem – tervezett

- Opcionális felhőszinkron (Google Drive / Supabase), alapból kikapcsolva.
- Továbbfejlesztett kijelzőfelismerés: perspektívakorrekció, OpenCV.
- Járművek összehasonlítása egymással.
- Elektromos és alternatív üzemanyagú járművek speciális funkciói
  (töltési görbe, otthoni/nyilvános töltés költsége).
- Play Store kiadás saját aláírókulccsal.
