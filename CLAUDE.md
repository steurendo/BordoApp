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
./gradlew :app:testDebugUnitTest         # JVM unit tests
./gradlew :app:testDebugUnitTest --tests "com.steurendo.bordo.ExampleUnitTest"            # one class
./gradlew :app:testDebugUnitTest --tests "com.steurendo.bordo.ExampleUnitTest.<method>"   # one method
./gradlew :app:connectedDebugAndroidTest # instrumented tests (needs a device)
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.steurendo.bordo.ExampleInstrumentedTest
```

The only tests are the Android Studio template examples.

Building needs Android SDK 37.1 (`:app`) and 37.0 (`:renderscript-toolkit`) and, for `:renderscript-toolkit`, the NDK version pinned in `renderscript-toolkit/build.gradle` plus CMake. The code targets JVM 17, while the Gradle daemon uses the toolchain in `gradle/gradle-daemon-jvm.properties`. The Google Services plugin needs `app/google-services.json`. Dependency versions live in `gradle/libs.versions.toml`.

## Modules

- `:app`: the application, a single activity hosting `BordoNavigator`.
- `:renderscript-toolkit`: vendored AOSP RenderScript Intrinsics Replacement Toolkit (Apache 2.0, C++/JNI), used for the blur. Keep its copyright headers. It contains both `build.gradle` and `build.gradle.kts`; Gradle uses `build.gradle`, and the `.kts` file is an unused stub.

## Architecture

The layers are `data` → `domain` ← `presentation`, wired with Hilt (`di/`). ViewModels talk to use cases (single-purpose classes with `operator fun invoke`), not to repositories. The exceptions are `RenameDialogViewModel`, which uses `AlbumManagementRepository` directly, and the intro and onboarding screens, which read and write the DataStore-backed `AppPreferences` object.

### Two sources of album state

This is the main thing to understand before touching any flow:

- `AlbumsRepository` (`OfflineAlbumsRepository`) holds the saved albums in Room, exposed as `Flow`s. Use cases are in `domain/usecases/albums`.
- `AlbumManagementRepository` is an in-memory singleton holding the one album currently being created or edited. Use cases are in `domain/usecases/album_management`.

The editing screens (layout definition, crop, effect selection) do not receive the album through navigation: destinations only carry indices, ids and flags. The previous screen must call `SetCurrentAlbumManagementUseCase` before navigating. The repository's `album` is `lateinit`, so reading it before it is set crashes, and it does not survive process death.

`changeMode` on the destinations tells whether the editing screens are working on an already saved album (`true`, opened from the preview, saved with `UpsertAlbumUseCase`) or on a new one (`false`, saved at the end with `PersistAlbumUseCase`).

### Photo storage

Photos of a new album are picker URIs until `PersistAlbumUseCase` copies them into the app's `filesDir` and rewrites the URIs. `AddPhotosToAlbumUseCase` does the same for photos added to a saved album. `UpsertAlbumUseCase` only writes the row and copies nothing. Crops are never applied to the stored file: they are kept as a `CropMask` of fractions (0 to 1) cut from each side, and `computedWidth`/`computedHeight`/`computedAspectRatio` take it into account.

`ImplIORepository.getImageDimensions` applies the EXIF orientation so that its sizes match what `ImageDecoder` and Coil decode.

### Room

There is one `albums` table; photos and effect parameters are stored as Gson JSON through type converters. Renaming fields of `AlbumPhoto`, `CropMask`, `EffectParamsParser` or the `EffectParams` subclasses, or values of `PaddingEffect`, therefore breaks existing rows without any schema change. The database uses `fallbackToDestructiveMigration`, so bumping its version without a migration wipes the user's albums.

### Padding effects

`utils/ImagePadding.kt` renders the exported bitmaps, and `GenerateAlbumToGalleryUseCase` runs it over the album and writes JPEGs to `DCIM/Bordo/<album name>`, deleting an existing folder of the same name first. The on-screen preview is a separate Compose implementation (`FramedPhotoDisplayer`, `AdaptiveAsyncImage`), so visual changes to an effect must be made in both. Blur previews also have a legacy branch for API 31 and below (`BordoApplication.USING_LEGACY_BLUR`).

`EffectParams` is polymorphic and is serialized through `EffectParamsParser`. Adding an effect means updating `PaddingEffect`, `EffectParams.init`, both directions of `EffectParamsParser`, `ImagePadding`, and the effect selection and preview UI.

### Presentation

Each screen in `presentation/ui/<screen>` is split into:

- `*Page`: collects state from the ViewModel, owns launchers and dialogs, and connects callbacks.
- `*Template`: stateless layout, used for previews with the data in `common/mock`.
- `*UiState` and `*ViewModel`, plus screen-specific `components/`.

Navigation 3 is used with a manually managed back stack in `BordoNavigator`; pages only expose callbacks. ViewModels that need arguments take their destination key through Hilt assisted injection (`@AssistedInject` with a `Factory`). `DefineLayoutDestination.refreshKey` makes each key unique, so that returning from the crop screen creates a new ViewModel that rereads the edited album.

Each layer has its own album model (`AlbumEntity`, `Album`, `AlbumUiModel`), converted by the functions in `data/mapper` and `presentation/mapper`. A new album field has to be added to all three and to the mappers.

## Conventions

- User-facing text goes in string resources, in both `res/values` (English, default) and `res/values-it` (Italian).
- Log through `utils/Logger`, not `android.util.Log`.
- Firebase is used only for Crashlytics; Analytics is deliberately not included. `INTERNET` and `ACCESS_NETWORK_STATE` are not declared in the app's manifest but are merged in from Crashlytics. The README and the published privacy policy describe what the app sends, so keep them in line with any change to permissions or Firebase dependencies.
