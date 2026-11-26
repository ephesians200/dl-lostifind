# DL LostiFind

A lost-and-found app for campuses, communities and cities, built with Kotlin and Jetpack Compose. People post what they have lost or found, browse and search reports, see them on a map, and chat with each other to verify and claim items.

## Features
- **Browse and search** lost and found reports, with filters by location and scope (campus, community, city, national, international)
- **Report an item** with a title, category, description, location and a photo taken with the camera or picked from the gallery (photos are compressed on the device)
- **Map view** with pins for reported items, using OpenStreetMap (osmdroid) and free-text location lookup
- **Chat** attached to each report, so the finder and the owner can verify an item
- **AI Match Finder** that compares a report with other reports and shows possible matches with a confidence score and a short reason
- **Accounts** with sign up, sign in and a security-question password reset
- **Report management:** owners can edit, delete or mark a report as resolved
- **Admin dashboard** to resolve or remove reports and to export a summary report with charts as PDF, DOCX or HTML
- **Notifications** when possible matches are found for a report

## How it is built
- **Language and UI:** Kotlin, Jetpack Compose, Material 3, Navigation Compose
- **State:** a shared `ViewModel` with `StateFlow`
- **Storage:** data is stored on the device (SharedPreferences with Gson), so the app works without a backend
- **Maps and location:** osmdroid and a Nominatim geocoding service
- **Images:** Coil, ExifInterface
- **Networking:** OkHttp
- **Reports:** charts drawn to bitmaps and exported to PDF, DOCX and HTML

```
app/src/main/java/com/dl/lostifind
├── MainActivity.kt
├── viewmodel/   AppViewModel
├── data/        models, local storage, geocoding, image storage, notifications, report generator
└── ui/          navigation, screens (feed, report, map, detail, profile, admin, auth, splash), components, theme
```

## Setup note: AI Match Finder
The AI Match Finder calls an AI model over HTTP. The repository ships with a placeholder instead of a key (`YOUR_ANTHROPIC_API_KEY_HERE` in `AppViewModel.kt`). To use the feature, add your own key, and for a production app route the request through your own server so the key is not stored inside the app.

## Build it yourself
1. Open the folder in Android Studio (JDK 17).
2. Let Gradle sync, then run on a device or emulator with Android 8.0 (API 26) or newer.

## Author
**Prince Oppong**, software and web developer and tech educator.
[Portfolio](https://princeoppong.safeoddsfootballtips.com/) · [LinkedIn](https://www.linkedin.com/in/ohenebaoppong/)
