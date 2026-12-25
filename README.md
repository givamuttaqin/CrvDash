# CRV Dash (versi 0.1)

## Persiapan (Windows)
1. Pasang JDK 17, set JAVA_HOME.
2. Pasang Android SDK command-line tools ke C:\Android\cmdline-tools\latest
3. Jalankan:  sdkmanager "platform-tools" "platforms;android-35" "build-tools;34.0.0"
   lalu:      sdkmanager --licenses
4. Set ANDROID_HOME=C:\Android
5. Di Infinix aktifkan USB debugging, sambungkan ke laptop.

## Pasang ke HP
Buka folder CrvDash di VS Code, lalu di terminal:

    .\gradlew.bat installDebug

Matikan USB debugging setelah selesai.
