# NapiFilm CloudStream Plugin

Magyar nyelvű CloudStream bővítmény a [napifilm.hu](https://napifilm.hu) oldalhoz.

## Funkciók

- Filmek és sorozatok böngészése
- Keresés (cím alapján)
- Műfaj szerinti szűrés (Akció, Horror, Sci-Fi, stb.)
- Sorozatok epizódlistája (évad/rész bontásban)
- Film részletes adatok: leírás, IMDB értékelés, műfaj, szereplők
- Lejátszás (VK Video és más embedek)

## Kategóriák

- Legújabb filmek és sorozatok
- Sorozatok
- Akció, Vígjáték, Horror, Sci-Fi, Dráma, Kaland, Romantikus, Animációs, Western, Török

## Telepítés CloudStream-be

1. Nyisd meg a CloudStream alkalmazást
2. Menj: **Beállítások → Bővítmények → + Hozzáadás**
3. Add meg a repo URL-t, vagy töltsd fel a `.cs3` fájlt manuálisan
4. Aktiváld a **NapiFilm** bővítményt

## Fordítás (fejlesztőknek)

A bővítmény a [cloudstream-extensions](https://github.com/recloudstream/cloudstream-extensions) sablont követi.

```bash
# A NapiFilm mappában:
./gradlew NapiFilm:make
```

## Fájlstruktúra

```
NapiFilm/
├── build.gradle.kts               # Plugin metadata (verzió, műfaj, ikon)
├── src/main/
│   ├── AndroidManifest.xml
│   └── kotlin/com/lagradost/cloudstream3/plugins/
│       ├── NapiFilmPlugin.kt      # Plugin belépési pont
│       └── NapiFilmProvider.kt    # Fő scraper logika
```
