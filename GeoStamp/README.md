# GeoStamp

A small, clean GPS camera: take a photo and it gets the address, coordinates and time stamped on it.

- No ads, no billing, no analytics, no Firebase
- No INTERNET permission (the app can't send anything off the phone)
- Plain Android location (no Google Play services, no Maps API key)
- Photos saved to `Pictures/GeoStamp`, with GPS also written into EXIF
- Settings: choose what to stamp (address, lat/long, date-time, altitude), decimal or DMS, custom note
- Android 10+ (minSdk 29)

## Build the APK

**GitHub (no setup):** push this folder to a new GitHub repo → Actions tab → "Build APK" → download `GeoStamp-debug-apk`.

**Android Studio:** File → Open this folder → Build → Build APK(s).

**Command line:** with JDK 17 and the Android SDK installed, `gradle assembleDebug`
→ `app/build/outputs/apk/debug/app-debug.apk`

Address lookup uses the phone's built-in geocoder, which needs mobile data or Wi-Fi; without it the stamp still shows coordinates and time.
