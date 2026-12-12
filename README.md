# Riffl (Android)

Native Android client for **Riffl**: review a music folder track by track and sort each file into
**keep**, **archive** or **delete**. Files live on the computer that runs
[`riffl-backend`](../riffl-backend); the phone browses, streams and sorts them over the local network.

Kotlin, Jetpack Compose, Material 3. The UI follows `design/interface.png` (sorting session) and
`design/explorateur.jpg` (folder selection). It is a separate app from `riffl-web`, not a port of it.

## Running it

1. Start the backend on your computer: `cd riffl-backend && npm install && npm run dev` (port 3000).
2. Build and install the app: `./gradlew installDebug` (or Run from Android Studio).
3. Point the app at the backend: on the folder screen, tap **Modifier** next to *Serveur*.
   - Emulator: the default `10.0.2.2:3000` already reaches your computer.
   - Phone: your computer's LAN address, e.g. `192.168.1.20:3000`, on the same Wi-Fi.

The address is checked with `GET /health` before it is saved.

## Using it

- **Choisir une source**: folders you used before, with their track count from the last scan.
  **Parcourir un autre dossier…** browses the server's folders (system back goes up one folder).
- **Lancer le tri** scans the folder and starts the session. Each track autoplays.
- Decide with the dock buttons, or swipe the cover: **←** delete, **→** keep, **↓** archive.
- **↶** next to the counter undoes the last decision. The pencil next to *Morceau en cours*
  (or a tap on the title) edits the title and artist.
- **Bibliothèque** opens the folder screen on top of the session; **Retour** resumes it.

## How sorting maps to the backend

| App | Backend | Effect on disk |
| --- | --- | --- |
| Keep | `POST /action` `keep` | moved to `<folder>/riffl/keep/` |
| Archive | `POST /action` `skip` | moved to `<folder>/riffl/skip/` |
| Delete | `POST /action` `delete` | moved to `<folder>/riffl/delete/`, nothing is erased |
| Undo | `POST /action/undo` | last move reverted (backend keeps this history in memory only) |
| Edit | `POST /action/rename` | tags written, file renamed after the title |

Rules kept from the web app: a track that plays to its end is archived (`skip`); a blank artist
keeps the existing tag; title validation is left to the backend, whose error codes are shown as
French messages. Rescanning a folder resumes where you stopped, since the backend ignores `riffl/`.

The backend has no authentication, so the app has none either: the only "login" is the server address.

## Architecture

```
app/src/main/java/com/aucta/riffl/
├── RifflApplication.kt   # AppContainer: manual DI (OkHttp, API, settings, player factory), Coil loader
├── MainActivity.kt       # edge-to-edge host
├── data/                 # RifflApi (OkHttp + kotlinx.serialization), DTOs, server address, recent folders
├── domain/               # ReviewSession: pure session state (cursor, decisions, undo, rename)
└── ui/
    ├── RifflNavHost.kt   # type-safe routes: Sources → Browse, Sources → Session
    ├── common/           # header, pill button, caption, error-code messages
    ├── library/          # Sources and Browse screens + ViewModels
    ├── session/          # Session screen, ViewModel, ExoPlayer wrapper, swipe, dock, summary, edit sheet
    └── theme/            # palette sampled from the designs, DM Serif Display + IBM Plex Mono
```

MVVM with one `StateFlow` of immutable UI state per screen. There is no repository layer: `RifflApi`
already is the single data source, and a pass-through wrapper would add nothing.

### Dependencies

| Library | Why |
| --- | --- |
| Navigation Compose | back stack across Sources, Browse and Session |
| Lifecycle ViewModel / runtime Compose | screen state that survives rotation |
| OkHttp + kotlinx.serialization | five JSON endpoints; Retrofit would add little |
| Media3 ExoPlayer | streaming with HTTP Range seeking, audio focus |
| Coil 3 | cover art (`GET /cover`) with caching, sharing the OkHttp client |
| Robolectric, Roborazzi, MockWebServer (tests only) | JVM screen rendering and HTTP fakes |

Icons are vector drawables in `res/drawable` rather than the large icons artifact. Fonts are bundled
(OFL licenses in `assets/licenses`).

## Tests

```bash
./gradlew testDebugUnitTest   # unit, ViewModel and Robolectric UI tests
./gradlew lintDebug
```

Screen tests render on the JVM and write screenshots to `app/build/outputs/roborazzi/` (Pixel 7,
small phone, landscape) — useful to compare with `design/`. They are not compared against golden
images.

## Known limits

- No background playback: leaving the app or opening the folder screen pauses the track.
- Landscape and very short windows scroll the single-column layout instead of using two panes.
- Cleartext HTTP is allowed for any host, because the backend is a self-hosted HTTP server at a
  user-entered address.
- Not run on a device or emulator during development: verified with unit, Robolectric UI and
  screenshot tests, plus the API client against a running backend.
