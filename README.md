# Copia

A free, local-first Android app for keeping everything you love — films, books, places,
recipes, albums, games, products, workouts — in one place.

No account. No cloud. No ads, trackers or subscriptions. Your library is one JSON file
in the app's private storage, and you can export it whenever you like.

*Copia* is Latin for abundance, a store of good things — the root of *cornucopia*.

---

## Features

- **One library, many kinds.** Every save is an item with a kind (14 of them), typed
  attributes, notes, a 0–5 rating, tags and a status: saved / wishlist / in progress / done.
- **Shelves** group items however you like — a trip, a gift list, a mood.
- **Lists** are checklists: packing, weeknight dinners, films to watch together.
- **Places** plots every item that has coordinates on a simple offline world view,
  grouped by city, with a shortcut into your maps app.
- **Journal** for a line a day, with moods and tags.
- **Travel** to tick off the countries you have been to.
- **Search and filters** across titles, notes, tags and attributes.
- **Cover images** from a link or a photo on your phone.
- **Coordinates from a title** through OpenStreetMap's Nominatim, when you ask for it.
- **Backup / restore** as a single JSON file; imports an Albo account export too.

## Build

The APK is built in CI, on the same dev/release split as my other Android projects:

- `.github/workflows/dev-build.yaml` — every push to `dev` or `main`, and every pull
  request: compiles and uploads `copia-dev-apk`.
- `.github/workflows/release-build.yaml` — every `v*` tag: compiles, builds a release APK
  named `copia-<tag>.apk` and attaches it to the GitHub release.

Release signing reads `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`,
`ANDROID_KEY_ALIAS` and `ANDROID_KEY_PASSWORD`. If they are not set the release falls back
lazily to the debug key with a warning, so a tag still produces an installable APK.

Locally, with a JDK 17 and an Android SDK:

```bash
gradle assembleDebug      # app/build/outputs/apk/debug/
gradle assembleRelease    # app/build/outputs/apk/release/
```

Both builds are signed with the debug key so the APKs install directly. To ship under
your own key, add a `signingConfigs.release` block in `app/build.gradle.kts` and point
`buildTypes.release.signingConfig` at it.

Requires: JDK 17, Android SDK platform 35, build-tools for API 35.
`minSdk 26`, `targetSdk 35`, application id `app.copia`.

## Layout

```
app/src/main/java/app/copia/
  MainActivity.kt   activity, navigation state, tab bar
  Model.kt          record types, kinds, statuses, JSON mapping
  Store.kt          persistence (one JSON file), CRUD, import/export, demo data
  Theme.kt          colours, light and dark
  Ui.kt             shared composables: cards, covers, stars, headers, empty states
  Library.kt        grid, search, filters, item detail
  Editor.kt         add / edit form, photo picker, geocoding
  Collections.kt    shelves and lists
  Places.kt         world dot view and grouped place list
  Journal.kt        daily entries
  Travel.kt         visited countries
  Settings.kt       the "More" hub, backup, import, erase
app/src/main/assets/countries.json   ISO country list
```

Stack: Kotlin, Jetpack Compose (Material 3), Coil for images, `org.json` for storage.
No database, no dependency injection, no navigation library — a single JSON document and
a small screen state machine keep the app easy to read and to audit.

## The data model

Items follow the shape Albo's own API uses, which is where the model came from:
`typeDetails.type`, `coverImages[].url`, `verdict.rating`, `currentCollectionIds`,
`tags[].name`, `coordinates.{latitude,longitude}`, `wishlist`, `isDone`.

`Store.kt` maps those onto the local record:

```
Extract(id, type, title, creator, summary, notes, coverUrl, link, status, rating,
        tags[], attributes{}, lat, lng, collectionIds[], createdAt, updatedAt)
```

The export is a single object: `{ app, schema, extracts[], shelves[], lists[], journal[],
visitedCountries[] }`.

Copia is an independent implementation of the "save everything" idea, not a port of
another app's code.

## Privacy

The app makes network requests in exactly two cases:

- loading a cover image you gave as an `http(s)` URL (Coil);
- the "Find from title" button, which queries `nominatim.openstreetmap.org`.

Nothing else leaves the device. There is no analytics SDK and no crash reporter.

## Credits

- Country list: ISO 3166 data.
- Geocoding and map data: OpenStreetMap contributors (ODbL).

## License

AGPL-3.0-or-later. See `LICENSE`.
