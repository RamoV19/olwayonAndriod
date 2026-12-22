#!/bin/bash
# Debian/Ubuntu: apt install aapt apksigner zipalign dalvik-exchange android-sdk-platform-23 default-jdk
set -e
cd "$(dirname "$0")"
JAR=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
rm -rf build; mkdir -p build/classes
javac -nowarn -source 8 -target 8 -encoding UTF-8 -bootclasspath "$JAR" -d build/classes $(find src -name '*.java')
dalvik-exchange --dex --min-sdk-version=26 --output=build/classes.dex build/classes
aapt package -f -M AndroidManifest.xml -S res -A assets -I "$JAR" -F build/raw.apk
(cd build && aapt add raw.apk classes.dex >/dev/null)
zipalign -f 4 build/raw.apk build/aligned.apk
[ -f key.jks ] || keytool -genkeypair -keystore key.jks -storepass android -alias uhr -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Always-On Uhr"
apksigner sign --ks key.jks --ks-pass pass:android --out AlwaysOnUhr.apk build/aligned.apk
