# WeatherSnap

A polished Android weather-report app built for the intern assignment.

---

## Setup & Run

1. Clone the repository and open in **Android Studio Hedgehog** or later.
2. No API keys required — uses Open-Meteo (free, open).
3. Connect a physical device or start an emulator (min SDK 26).
4. Run the `app` configuration. Build and install normally.

> The camera screen requires a physical device for live preview.
> Emulator camera preview works on AVDs with "VirtualScene" selected.

---

## Tech Stack

| Layer | Libraries |
|---|---|
| UI | Jetpack Compose + Material 3 |
| Architecture | MVVM + Repository |
| DI | Hilt |
| Navigation | Navigation Compose |
| Network | Retrofit 2 + Gson + OkHttp |
| Local DB | Room |
| Camera | CameraX |
| Image loading | Coil |
| Testing | MockK + coroutines-test |

---

## Screen Flow

```
WeatherScreen
    ↓ (Create Report)
CreateReportScreen ←→ CameraScreen
    ↓ (Save)
SavedReportsScreen
```

---

## Developer Judgment Challenge — Lifecycle / Data-loss Protection

### Approach

`CreateReportViewModel` uses **`SavedStateHandle`** as the single source of truth
for all in-progress draft state:

| Key | Value |
|---|---|
| `draft_notes` | User's current notes string |
| `draft_raw_image_path` | Absolute path to raw CameraX capture |
| `draft_compressed_image_path` | Absolute path to compressed JPEG |
| `draft_original_size` | Raw file size in bytes |
| `draft_compressed_size` | Compressed file size in bytes |

The **weather snapshot** is frozen at navigation time: it is passed as a
URL-encoded JSON string nav argument (`weatherJson`) and deserialized once inside
the ViewModel constructor. It is **never re-fetched**, so rotation or process death
cannot silently swap a different weather snapshot under the user.

Because `SavedStateHandle` is backed by the system's `Bundle` (written to disk by
the framework before the process is killed), all draft state survives:

- **Configuration changes** (rotation, font-size change)
- **Process death** while the app is in the background
- **System-initiated task removal** on low-memory devices

### Duplicate-save prevention

The `saved` boolean flag is set to `true` immediately after a successful Room
insert. `onCleared()` only deletes temp files when `saved == false`, so:

- If the user saves → temp files are NOT deleted by `onCleared`.
- If the user discards (back without saving) → `onCleared` deletes both the raw
  capture and the compressed file, preventing indefinite file leaks.
- If the process is killed mid-save the next open restores the draft from
  `SavedStateHandle`; the user can attempt to save again — no duplicate row is
  written because the first insert either completed (in which case `clearDraftKeys`
  removed the handle entries) or failed (in which case nothing was inserted).

### Tradeoffs

- `SavedStateHandle` serialises to `Bundle`, which has a ~1 MB limit. We store
  only small primitives (strings, longs) — never the bitmap itself — so this limit
  is not a concern.
- A more robust alternative for very large drafts would be a "draft" Room table or
  a `DataStore` entry; that would add schema complexity but handle arbitrarily large
  state and survive full reinstalls.
- The compressed image file is written to `context.filesDir` (internal storage),
  which does not require any storage permissions and is private to the app.

---

## Image Compression

`ImageCompressor` (IO dispatcher):
1. Decodes the raw JPEG with a calculated `inSampleSize` to avoid OOM on large captures.
2. Re-encodes to JPEG at **60% quality** with a max dimension of 1280 px.
3. Returns original and compressed byte counts displayed in both `CreateReportScreen`
   and `SavedReportsScreen`.

---

## Network Logging

OkHttp `HttpLoggingInterceptor` is added **only in debug builds** via:

```kotlin
if (BuildConfig.ENABLE_NETWORK_LOGGING) {
    builder.addInterceptor(HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    })
}
```

Release builds have `ENABLE_NETWORK_LOGGING = false` so no request bodies are
logged in production.

---

## City Suggestion Cache

`WeatherRepository` maintains a `LinkedHashMap`-based LRU cache (max 50 entries).
Repeated queries for the same string return the cached list immediately with zero
network calls. The cache lives for the process lifetime; it is intentionally
in-memory only (no disk cache) because geocoding results are not user data.
