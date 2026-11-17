# Spend Tracker (Android) - get the APK without Android Studio
1. Create a free account at github.com, make a new repository (private is fine).
2. Click "uploading an existing file", drag in EVERYTHING from this folder (including the hidden .github folder), commit.
3. Open the Actions tab -> "Build APK" -> wait ~5 min -> open the run -> download "SpendTracker-apk".
4. Unzip, send app-debug.apk to your phone, install it (allow "install unknown apps").
5. Open the app, allow SMS + notifications, then switch on "Spend Tracker" on the Notification access screen.

With Android Studio instead: open this folder and press Run.
If super.money payments aren't detected, check its package id in PayListener.kt.
