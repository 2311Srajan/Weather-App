# Weather

A native Android weather app in Kotlin and Jetpack Compose. It keeps working when the internet does not.

[![Android](https://github.com/2311Srajan/Weather-App/actions/workflows/android.yml/badge.svg)](https://github.com/2311Srajan/Weather-App/actions/workflows/android.yml)

**[Download the APK](https://github.com/2311Srajan/Weather-App/releases/latest)** (Android 8.0 or later)

| Forecast | City search | Offline, saved forecast | Offline, first launch |
|---|---|---|---|
| ![Forecast for Indore](docs/2-forecast.png) | ![Search results](docs/4-search.png) | ![Saved forecast with a notice](docs/5-offline-saved-forecast.png) | ![Error with a Try again button](docs/1-first-launch-offline.png) |

The screenshots come from the real app on an Android 14 emulator. `scripts/demo.sh` takes them, switching airplane mode on and off.

## What it does

- Current weather, the next 24 hours and 7 days for any city.
- **Feels like and advice:** how far the felt temperature is from the real one, what to wear, and a warning for a storm, snow, rain, strong wind or fog ahead.
- The last forecast is saved on the phone. The app shows it at once, then updates it.
- If an update fails, the old forecast stays with its time, the reason and **Retry**.
- Offline, slow connection, server error and unreadable data each get their own message.

## How it is built

MVVM, with data flowing one way:

```
WeatherScreen  -- taps -->  WeatherViewModel  -- suspend calls -->  WeatherRepository
   (Compose)  <- StateFlow -    (state)       <- Weather or Failure -  (Retrofit + file)
```

| Part | File |
|---|---|
| Screens, no state of their own | `ui/WeatherScreen.kt` |
| State: loading, failed, loaded, search | `WeatherViewModel.kt` |
| Network, saved forecast, failure types | `data/WeatherRepository.kt` |
| Feels-like note and advice rules | `data/Advice.kt` |
| API calls and JSON | `data/WeatherApi.kt` |

Choices worth knowing:

- **Rotation does not reload.** The ViewModel outlives the Activity. `collectAsStateWithLifecycle` stops collecting in the background.
- **Search waits 350 ms.** Each key press cancels the last search job, so fast typing sends one request.
- **Choosing a new city cancels the old request,** so a late answer cannot replace the new city.
- **Advice is hidden when an update fails.** Old advice such as "Rain around 5 PM" could be wrong.
- **`CancellationException` is rethrown.** A cancelled coroutine is not an error to show.

## Run it

Open the folder in Android Studio and press Run, or:

```bash
./gradlew installDebug
./gradlew testDebugUnitTest          # 18 unit tests: ViewModel, repository and advice
./gradlew connectedDebugAndroidTest  # 7 Compose UI tests, needs a device
```

No API key is needed. GitHub Actions runs lint and all 25 tests on every push, the UI tests on an emulator.

## Performance

Turning on R8, which removes unused code and resources, gave:

| | Before | After |
|---|---|---|
| Release APK | 7.16 MB | 1.30 MB |
| Cold start, median of 30 | 1,324 ms | 1,021 ms |

Measured on 20 December 2026 with `scripts/perf.sh` on an Android 14 emulator in GitHub Actions ([run](https://github.com/2311Srajan/Weather-App/actions/runs/50580114406)). Single launches varied from 802 to 2,426 ms, and a real phone will give other numbers.

## Limits

- Advice uses simple fixed rules. It is not an official weather warning.
- One city at a time, no location permission and no notifications.
- The release APK is signed with a debug key and is not on the Play Store.

Built with AI coding tools. Weather data by [Open-Meteo](https://open-meteo.com/) (CC BY 4.0).
