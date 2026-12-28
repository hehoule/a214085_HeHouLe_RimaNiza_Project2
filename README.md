# a214085_HeHouLe_RimaNiza_Project2

**H2O FLOW — He Houle, A214085, RimaNiza · SDG 3: Good Health and Well-being**

H2O FLOW helps students track drinks, follow a self-chosen daily goal, check local weather and share public refill points. Personal drinks and settings remain in Room. Community points are stored in Firebase Firestore. The app supports awareness and planning; it does not calculate a medical water requirement.

[Course portfolio](https://hehoule.github.io/a214085_HeHouLe_RimaNiza_Project2/) · [Watch Project 2](https://youtu.be/Cq031gmxk7c) · [Project 1](https://github.com/hehoule/a214085_HeHouLe_RimaNiza_Project1)

## Features and eight screens

| Screen | Purpose |
|---|---|
| Dashboard | Total, progress, remaining amount and cup equivalents |
| Add intake | Validate and save a drink to Room |
| Intake history | Observe and display saved records |
| Record detail | Edit or delete a selected record |
| Remaining plan | Explain progress towards the personal goal |
| Personal goal & cup size | Save preferences in Room |
| Location & weather | Request foreground location and fetch current Open-Meteo conditions |
| Community refill points | Read Firestore points; explicitly share a public point and delete one's own points |

## Four required integrations

- **Room:** `data/local`, `OfflineHydrationRepository`; records and settings persist across app restarts.
- **REST API:** `WeatherApi` and `OpenMeteoWeatherRepository`; Retrofit/Gson, HTTPS, timeouts and error states. No API key is required for this classroom use of the public Open-Meteo endpoint.
- **Location/GPS:** `DeviceLocationSource`; foreground permission, fresh location callback, timeout and listener cleanup. The coordinates drive the weather request and an optional refill-point submission.
- **Firestore:** `FirestoreCommunityRepository`; anonymous authentication, a shared `refill_points` collection, server timestamps, ownership rules and cache/pending/server-confirmed UI states.

## Open and configure

1. Extract the repository and open the `Android` directory containing `settings.gradle.kts` in Android Studio. The build retains the working Lab 5 SDK/Gradle versions, including AGP 9.2.1 and SDK 37. Install the requested SDK/JDK components and sync.
2. For cloud functionality, create a Firebase project and register the exact Android package `com.example.a214085_hehoule_rimaniza_project2`.
3. Download its `google-services.json` to **`app/google-services.json`**. Enable **Anonymous** Firebase Authentication, create the default **Cloud Firestore Standard** database, and publish `firebase/firestore.rules`.
4. Sync and rebuild after adding the configuration. Without that file, local logging and weather remain available, but the community screen explicitly reports that cloud setup is missing. Set up Firebase to test sharing.
5. Run on a device or emulator. Allow location while using the app. Precise location is needed for sharing points with accuracy of 100 m or better. Weather can use approximate location.
6. If using an emulator, supply a location in its Extended Controls. State in the video that the sensor input is simulated; do not describe an invented demo point as a verified real refill location.


## Architecture

`Screen event → shared HydrationViewModel → repository → Room / Retrofit / Firestore`

`Location permission → LocationManager callback → device coordinates → weather API / consented community submission`

Screens contain UI and navigation callbacks. The ViewModel owns validation, calculations, asynchronous operations and observable state. Repository interfaces allow tests to replace network and storage. The root navigation container provides a shared ViewModel rather than creating one per screen.

## Run checks

Windows, from the project directory:

```bat
gradlew.bat :app:assembleDebug :app:testDebugUnitTest
gradlew.bat :app:connectedDebugAndroidTest
```

The second command requires a running emulator or connected device. The student verified the app manually on an emulator, including a drink entry retained after restart, a location and weather request, and a refill point confirmed in the Firestore console. Automated test results have not been verified.

## Course portfolio

Open [the portfolio](docs/index.html) locally or use the published site linked above. The site includes five labs and both projects. Screenshots can be opened at full resolution. The GPS sample uses a simulated location.

## Limitations

- A new Android package is used for this assignment; Lab 5 data is not automatically copied into Project 2.
- “Start a new day” clears the current Room records after confirmation. This is a current-day log, not a date-indexed archive with an automatic midnight reset.
- Firestore lists the latest 50 community points; when coordinates are available, the ViewModel sorts those results by straight-line distance locally. Locations are user submitted and not verified for water quality or access.
- Anonymous ownership belongs to the current app installation. Uninstalling/clearing app data may lose ownership access; the project administrator can remove demo points in the Firebase console.
- A queued cloud write remains pending until Firestore confirms it. A cached list is not proof of a successful upload. Internet access is needed for first cloud sign-in and live weather.
- The Android Firebase configuration file must be supplied separately. The portfolio links to videos hosted on YouTube.

## References and acknowledgement

- [Android Room](https://developer.android.com/training/data-storage/room)
- [Android location permissions](https://developer.android.com/develop/sensors-and-location/location/permissions)
- [Retrofit](https://square.github.io/retrofit/)
- [Open-Meteo API](https://open-meteo.com/en/docs), weather data attribution: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)
- [Firebase Android setup](https://firebase.google.com/docs/android/setup), [Firestore](https://firebase.google.com/docs/firestore), [Security Rules](https://firebase.google.com/docs/firestore/security/get-started)
- [GitHub Pages](https://docs.github.com/en/pages/getting-started-with-github-pages/creating-a-github-pages-site)
- [United Nations SDG 3](https://sdgs.un.org/goals/goal3)

I used ChatGPT to help interpret the brief, draft and revise code, investigate build errors and prepare the portfolio.
