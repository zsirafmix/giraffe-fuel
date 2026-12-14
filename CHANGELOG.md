# Changelog

## 1.0.1 – 2026-12-14

- **GPS-alapú benzinkút-azonosítás internetről**: a helyszín rögzítésekor az
  app az OpenStreetMap adataiban (Nominatim, tartalékként Overpass) megkeresi
  a közeli benzinkutakat, és a legközelebbi nevét címével együtt automatikusan
  kitölti, ha üres a mező. Több jelölt közül koppintással választható, a név
  kézzel mindig felülírható; ha nincs találat vagy nincs internet, az app
  őszintén jelzi, és a kézi bevitel marad. Ehhez INTERNET engedély került be;
  a koordináták csak az azonosítás pillanatában kerülnek elküldésre.
- Egységtesztek a benzinkút-kereső válaszfeldolgozására és távolságszámításra.
- Részletes dokumentáció: bővített README, valamint `docs/mukodes.md`,
  `docs/architektura.md`, `docs/adatmodell.md`,
  `docs/fejlesztoi-utmutato.md` és bővített ütemterv.

## 1.0.0 – 2026-12-14

Első kiadás (1. ütem + a 2. ütem egy része):

- Járműkezelés korlátlan számú járművel (benzin/dízel/hibrid/PHEV/elektromos/LPG/CNG).
- Kétfotós tankolásrögzítés: benzinkút kijelzője vagy blokk + műszerfal,
  CameraX kamera, ML Kit offline OCR, galéria és kézi bevitel.
- Matematikai ellenőrzés (mennyiség × ár ≈ végösszeg), hiányzó érték számítása.
- Room adatbázis, MVVM, piszkozat-automatamentés.
- Tényleges fogyasztás teletankolástól teletankolásig, részleges tankolásokkal.
- Műszerfal-főképernyő körműszerrel, trenddel és intelligens elemzésekkel.
- Kereshető tankolásnapló szerkesztéssel/törléssel.
- Statisztikák: fogyasztás, ár, havi költség, benzinkút-összehasonlítás,
  tényleges vs. fedélzeti fogyasztás; időszakszűrők.
- Szerviz- és költségnapló, útiköltség-kalkulátor.
- CSV/JSON export Storage Access Frameworkkel, opcionális GPS-rögzítés.
- Demómód külön jelölt mintaadatokkal, sötét/világos/rendszer téma.
- Egységtesztek a fogyasztásszámításra és az OCR-adatfeldolgozásra.
