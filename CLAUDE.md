# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

Bordo is an Android app (Kotlin, Jetpack Compose) that gives every photo in an album the same aspect ratio without cropping: one photo is the *reference*, and all others are padded (white/black or blurred background) to match its ratio. All photo processing happens on the device.

## Commands

On Windows PowerShell use `.\gradlew.bat` instead of `./gradlew`.

```bash
./gradlew :app:assembleDebug             # build the debug APK
./gradlew :app:installDebug              # build and install on a connected device/emulator
./gradlew :app:lintDebug                 # Android lint
```

Building needs Android SDK 37.1 (`:app`) and 37.0 (`:renderscript-toolkit`) and, for `:renderscript-toolkit`, the NDK version pinned in `renderscript-toolkit/build.gradle` plus CMake. The code targets JVM 17, while the Gradle daemon uses the toolchain in `gradle/gradle-daemon-jvm.properties`. The Google Services plugin needs `app/google-services.json`. Dependency versions live in `gradle/libs.versions.toml`.

## Modules

- `:app`: the application, a single activity hosting `BordoNavigator`.
- `:renderscript-toolkit`: vendored AOSP RenderScript Intrinsics Replacement Toolkit (Apache 2.0, C++/JNI), used for the blur. Keep its copyright headers. It contains both `build.gradle` and `build.gradle.kts`; Gradle uses `build.gradle`, and the `.kts` file is an unused stub.

## Architecture

The app follows Clean Architecture, with the layers as packages of `:app` (under `com/steurendo/bordo`) rather than separate modules, so the compiler does not enforce the boundaries. Dependencies point inwards, `data` → `domain` ← `presentation`: `domain` must not import from `data` or `presentation`, and those two must not import from each other.

- `domain/`
  - `model`: `Album`, `AlbumPhoto`, `CropMask`, `PhotoSize`, `PaddingEffect`, `EffectParams` (sealed).
  - `cropping`: `CropMaskEditor`, the crop geometry (dragging sides and corners, moving, fitting to the reference ratio).
  - `repository`: the repository interfaces.
  - `usecases`: single-purpose classes with `operator fun invoke`, grouped in `albums`, `album_management`, `gallery`, `intro` and `io`.
- `data/`
  - `repository`: the implementations of the `domain` interfaces.
  - `db`: Room (`dao`, `database`, `entities`, `converters`) and `serialization`, with the JSON form of the effect parameters (`EffectParamsParser`).
  - `prefs`: the DataStore preferences.
  - `mapper`: `AlbumEntity` ↔ `Album`.
- `presentation/`
  - `ui`: one package per screen.
  - `navigation`: `BordoNavigator` and the `destinations`.
  - `common`: shared components, UI models and preview mocks.
  - `mapper`: `Album` ↔ `AlbumUiModel`.
  - `theme`: the Compose theme.
- `di/`: the Hilt modules; `RepositoryModule` binds each repository interface to its implementation, so a new repository needs an entry there.
- `utils/`: `Logger`, `ImagePadding` and bitmap helpers, used by all layers.
- `app/`: `BordoApplication`.

ViewModels talk to use cases, not to repositories. `domain` must stay free of Android types: photo URIs are plain strings there, and bitmaps are handled only in `data` and `presentation`. The only indirect dependency left is `utils/Logger`.

Preferences go through `PreferencesRepository`, which exposes one getter and setter per preference. Its implementation uses the DataStore-backed `AppPreferences` object and sets the defaults; a preference without a default is exposed as a nullable `Flow`.

### Two sources of album state

This is the main thing to understand before touching any flow:

- `AlbumsRepository` (`OfflineAlbumsRepository`) holds the saved albums in Room, exposed as `Flow`s. Use cases are in `domain/usecases/albums`.
- `AlbumManagementRepository` is a singleton holding the one album currently being created or edited, in memory and in a draft file. Use cases are in `domain/usecases/album_management`.

The editing screens (layout definition, crop, effect selection) do not receive the album through navigation: destinations only carry indices, ids and flags. The previous screen must call `SetCurrentAlbumManagementUseCase` before navigating. Every `setAlbum` also writes the album to `current_album.json` in `noBackupFilesDir`, and `getAlbum` falls back to that file, so the screens can be restored after process death. Reading it when it was never set still crashes.

`changeMode` on the destinations tells whether the editing screens are working on an already saved album (`true`, opened from the preview, saved with `UpdateAlbumUseCase` from the layout screen and `UpsertAlbumUseCase` from the effect screen) or on a new one (`false`, saved at the end with `PersistAlbumUseCase`).

### Photo storage

Photos of a new album are picker URIs until `PersistAlbumUseCase` copies them into the app's `filesDir` and rewrites the URIs. `AddPhotosToAlbumUseCase` does the same for photos added to a saved album. `UpsertAlbumUseCase` only writes the row and copies nothing. `UpdateAlbumUseCase` writes the row of a saved album, copying the photos just added and deleting the files of those no longer in it, so use it whenever the photos may have changed. Crops are never applied to the stored file: they are kept as a `CropMask` of fractions (0 to 1) cut from each side, and `computedWidth`/`computedHeight`/`computedAspectRatio` take it into account.

Photos are chosen only through the system photo picker, so the app declares no storage or media permission. `filesDir` and the database are excluded from the cloud backup (`backup_rules.xml` and `data_extraction_rules.xml`).

The functions of `IORepository` are `suspend` and switch to `Dispatchers.IO` themselves. The use cases that copy or delete files run in `NonCancellable`, because the screen that starts them may be closed before they finish.

`ImplIORepository.getImageDimensions` applies the EXIF orientation so that its sizes match what `ImageDecoder` and Coil decode.

### Room

There is one `albums` table; photos and effect parameters are stored as Gson JSON through type converters. Renaming fields of `AlbumPhoto`, `CropMask`, `EffectParamsParser` or the `EffectParams` subclasses, or values of `PaddingEffect`, therefore breaks existing rows without any schema change. There is no destructive fallback: bumping the database version requires a hand-written `Migration`, otherwise the app crashes when it opens an existing database. `exportSchema` is off, so `AutoMigration` is not available.

### Padding effects

`utils/ImagePadding.kt` renders the exported bitmaps, and `ImplGalleryRepository.exportPhoto` uses it to write one JPEG. `GenerateAlbumToGalleryUseCase` runs the export over the album into `DCIM/Bordo/<album name>`, deleting the images the app had already exported there first. It works only through `MediaStore`, because direct file access to shared storage fails on API 29. `IsAlbumNameValidUseCase` rejects names that cannot be a folder name. Exports are limited to about 50 megapixels (`ImagePadding.getExportScale`). The on-screen preview is a separate Compose implementation (`FramedPhotoDisplayer`, `AdaptiveAsyncImage`), so visual changes to an effect must be made in both. Blur previews also have a legacy branch for API 31 and below (`USING_LEGACY_BLUR` in `presentation/common/shared_modules`).

`EffectParams` is polymorphic and is serialized through `EffectParamsParser`. Adding an effect means updating `PaddingEffect`, `EffectParams.init`, both directions of `EffectParamsParser`, `ImagePadding`, and the effect selection and preview UI.

### Presentation

Each screen in `presentation/ui/<screen>` is split into:

- `*Page`: collects state from the ViewModel, owns launchers and dialogs, and connects callbacks.
- `*Template`: stateless layout, used for previews with the data in `common/mock`.
- `*UiState` and `*ViewModel`, plus screen-specific `components/`.

Navigation 3 is used with a manually managed back stack in `BordoNavigator`; pages only expose callbacks. ViewModels that need arguments take their destination key through Hilt assisted injection (`@AssistedInject` with a `Factory`). `DefineLayoutDestination.refreshKey` makes each key unique, so that returning from the crop screen creates a new ViewModel that rereads the edited album. Destinations without arguments must be `data object`s: Navigation 3 keys the saved state on `toString()`, which for a plain `object` changes at every process start, losing for example a pending photo picker result.

Each layer has its own album model (`AlbumEntity`, `Album`, `AlbumUiModel`), converted by the functions in `data/mapper` and `presentation/mapper`. A new album field has to be added to all three and to the mappers.

## Conventions

- User-facing text goes in string resources, in both `res/values` (English, default) and `res/values-it` (Italian).
- Log through `utils/Logger`, not `android.util.Log`.
- Firebase is used only for Crashlytics; Analytics is deliberately not included. `INTERNET` and `ACCESS_NETWORK_STATE` are not declared in the app's manifest but are merged in from Crashlytics. The README and the published privacy policy describe what the app sends, so keep them in line with any change to permissions or Firebase dependencies.
