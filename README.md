<p align="center"><img src="design/logo.jpg" alt="Riffl logo" width="120"></p>

# Riffl (Android)

Standalone Android app for **Riffl**: review a music folder on your phone track by track and sort
each file into **keep**, **archive** or **delete**. Everything happens on the device: no server,
no account, no network access (the app does not even request the `INTERNET` permission).

Kotlin, Jetpack Compose, Material 3. `../riffl-web` and `../riffl-backend` describe the product's
behavior; they are references, not runtime dependencies.

<table>
  <tr>
    <th>Folder selection</th>
    <th>Sorting session</th>
  </tr>
  <tr>
    <td><img src="design/screenshots/folder-selection.png" alt="Folder selection screen" width="260"></td>
    <td><img src="design/screenshots/sorting-session.png" alt="Sorting session screen" width="260"></td>
  </tr>
</table>

These are JVM renders of the real screens, as in the screen tests (see [Tests](#tests)); the session
shows a track with embedded cover art. The design references they follow are
`design/explorateur.jpg` (folder selection) and `design/interface.png` (sorting session).

## Installing it on a phone

Riffl is not published on any store yet: you build the APK yourself and install it. Requirements:
Android 8.0+ (API 26) on the phone, JDK 17+ and the Android SDK on the computer (installing
Android Studio gives you both).

Build the APK:

```bash
./gradlew assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk
```

Then pick one of these ways to get it onto the phone.

### Option A: over USB with adb (recommended)

1. On the phone, enable developer options: **Settings → About phone**, tap **Build number** seven
   times.
2. In **Settings → System → Developer options**, turn on **USB debugging**.
3. Plug the phone in and accept the *Allow USB debugging?* prompt on the phone.
4. Check it is seen, then install:

   ```bash
   adb devices                 # the phone must be listed as "device", not "unauthorized"
   ./gradlew installDebug      # or: adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

From Android Studio, the same thing is: select the phone in the device list, then **Run ▶**.

On Android 11+ you can skip the cable: **Developer options → Wireless debugging → Pair device with
pairing code**, then `adb pair <ip>:<pairing-port>` and `adb connect <ip>:<port>` before
`./gradlew installDebug`.

### Option B: copy the APK file

1. Send `app-debug.apk` to the phone (USB file transfer, cloud drive, messaging app…).
2. Open it from the phone's file manager or downloads.
3. Android asks to allow installs from that app (**Install unknown apps**): allow it once, go back,
   and tap **Install**. Play Protect may warn about an unknown developer; choose to install anyway.

### Updating and uninstalling

Installing a newer build over the old one keeps the app's data (picked folders, undo history).
The APK is signed with your machine's debug key: an APK built on another computer has a different
signature, and Android refuses to install it over yours (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`).
Uninstall first in that case (`adb uninstall com.aucta.riffl`); sorted files stay where they are,
only the undo history is lost.

## First launch

1. On the folder screen, tap **Parcourir un autre dossier…** and pick a music folder in the system
   picker, then **Utiliser ce dossier** / **Autoriser**.
2. Tap **Lancer le tri**.

That is the only setup. No runtime permission is asked: the folder picker's grant is the user's
consent, and it covers reading, moving, renaming and re-tagging the files inside that folder. The
grant is persisted, so the folder stays in the list across restarts.

To try it on an emulator, push some audio first, e.g. `adb push *.mp3 /sdcard/Music/`.

## Using it

- **Choisir une source**: folders you picked before, with their track count from the last scan.
- **Lancer le tri** scans the folder and starts the session. Each track autoplays.
- Decide with the dock buttons, or swipe the cover: **←** delete, **→** keep, **↓** archive.
- **↶** next to the counter undoes the last decision, even one made before the app was closed.
  The pencil next to *Morceau en cours* (or a tap on the title) edits the title and artist.
- **Bibliothèque** opens the folder screen on top of the session; **Retour** resumes it.

## File organization

Riffl keeps the web product's physical organization. Picking a folder and starting a session
creates, inside it:

```
<folder>/riffl/keep/     tracks marked KEEP
<folder>/riffl/skip/     tracks marked ARCHIVE
<folder>/riffl/delete/   tracks marked DELETE
```

| Action | Effect on storage |
| --- | --- |
| Keep | file moved to `riffl/keep/` |
| Archive | file moved to `riffl/skip/` |
| Delete | file moved to `riffl/delete/`; **nothing is erased**, you remove them yourself later |
| Undo | last move of this folder reverted (history kept in Room, survives restarts) |
| Edit | tags written into the file, then the file renamed after the title |

A scan lists audio files (`mp3`, `m4a`, `mp4`, `wav`, `ogg`, `flac`) in the folder and its
subfolders, skipping hidden entries and every `riffl/` folder, so already sorted tracks never come
back and a new session resumes where the last one stopped. A move never replaces a file: a name
already taken in the target folder is reported instead.

Rules kept from the web app: a track that plays to its end is archived; a blank artist keeps the
existing tag; titles with path separators, `..` or characters shared storage rejects are refused.

## Architecture

```
app/src/main/java/com/aucta/riffl/
├── RifflApplication.kt   # AppContainer: manual DI (library, history, recent folders, player factory)
├── MainActivity.kt       # edge-to-edge host
├── data/
│   ├── MusicLibrary.kt   # scan, sort into riffl/, undo, rename: Riffl's rules, storage-agnostic
│   ├── DocumentStore.kt  # the few filesystem calls MusicLibrary needs + StorageException codes
│   ├── SafDocumentStore.kt # DocumentStore over the Storage Access Framework, folder grant helper
│   ├── AudioTags.kt      # jaudiotagger tag writing
│   ├── SortHistory.kt    # Room: one row per move, per folder, for undo
│   └── RecentFolders.kt  # picked folders and their last track count (SharedPreferences)
├── domain/               # ReviewSession: pure session state (cursor, decisions, restore, rename)
└── ui/
    ├── RifflNavHost.kt   # type-safe routes: Sources → Session; launches the folder picker
    ├── common/           # header, pill button, caption, error-code messages
    ├── library/          # Sources screen + ViewModel
    ├── session/          # Session screen, ViewModel, ExoPlayer wrapper, swipe, dock, summary, edit sheet
    └── theme/            # palette sampled from the designs, DM Serif Display + IBM Plex Mono
```

MVVM with one `StateFlow` of immutable UI state per screen; storage work runs on `Dispatchers.IO`.
The files are the source of truth: a session is rebuilt by scanning what is left outside `riffl/`,
and Room only remembers how to put sorted files back.

Why the Storage Access Framework rather than MediaStore: Riffl must create `riffl/` folders and move
files between arbitrary folders. With MediaStore, every move or edit of a file the app did not create
needs its own consent dialog, and folders cannot be created directly. One folder grant through SAF
covers all of it.

### Dependencies

| Library | Why |
| --- | --- |
| Navigation Compose, kotlinx.serialization | type-safe routes; recent folders stored as JSON |
| Lifecycle ViewModel / runtime Compose | screen state that survives rotation |
| Media3 ExoPlayer | plays the document URI directly, audio focus, seeking |
| Room | sorting history for undo across restarts |
| jaudiotagger | writes title/artist tags (Android can read tags, not write them) |
| Coil 3 | displays the embedded cover art |
| Robolectric, Roborazzi (tests only) | JVM screen rendering |

Lightweight preferences use `SharedPreferences` (one list of folders): DataStore would add a
dependency for no gain here.

## Tests

```bash
./gradlew testDebugUnitTest   # unit, ViewModel and Robolectric UI tests
./gradlew lintDebug
```

`MusicLibrary` and `SessionViewModel` are tested against a real temporary folder of real audio files
(`test/resources/audio`) and an in-memory Room database: scanning, the `riffl/` layout, moves,
name conflicts, undo (also after a restart and after a file vanished), tag writing and renaming are
checked on actual files. `SafDocumentStore` itself only runs on a device.

Screen tests render on the JVM and write screenshots to `app/build/outputs/roborazzi/` (Pixel 7,
small phone, landscape) — useful to compare with `design/`. They are not compared against golden
images.

## Known limits

- No background playback: leaving the app or opening the folder screen pauses the track.
- Landscape and very short windows scroll the single-column layout instead of using two panes.
- Moves rely on the provider supporting `DocumentsContract.moveDocument` (local storage and SD
  cards do); cloud providers shown in the picker may refuse, which is reported as a move error.
- Not yet run on a device or emulator: verified with unit, Robolectric UI and screenshot tests.
- Only debug builds are installable: the release build type has no signing config, and there is no store listing.
