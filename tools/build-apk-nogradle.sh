#!/bin/sh
# Builds the debug APK without Gradle: aapt2 + javac + d8 + zipalign + apksigner (same way as Fit3 Flash / Fit3 Maps).
#   ANDROID_JAR=<sdk>/platforms/android-30/android.jar BT=<sdk>/build-tools/34.0.0 sh tools/build-apk-nogradle.sh
set -e
cd "$(dirname "$0")/.."
ANDROID_JAR=${ANDROID_JAR:-/tmp/ap/android-30/android.jar}
BT=${BT:-/tmp/sdk/android-14}
O=build-nogradle; rm -rf $O; mkdir -p $O/classes $O/dex
# the Gradle build gets the package from "namespace"; aapt2 needs it in the manifest
sed 's#<manifest xmlns:android="http://schemas.android.com/apk/res/android">#<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="org.fit3.nexus" android:versionCode="24" android:versionName="0.24"><uses-sdk android:minSdkVersion="26" android:targetSdkVersion="35"/>#' \
  app/src/main/AndroidManifest.xml > $O/AndroidManifest.xml
$BT/aapt2 compile --dir app/src/main/res -o $O/res.zip
$BT/aapt2 link -I $ANDROID_JAR --manifest $O/AndroidManifest.xml -o $O/base.apk $O/res.zip -A app/src/main/assets --auto-add-overlay
javac -parameters -encoding UTF-8 -source 8 -target 8 -bootclasspath $ANDROID_JAR:$BT/core-lambda-stubs.jar -cp $ANDROID_JAR -d $O/classes $(find app/src/main/java -name '*.java') 2>&1 | grep -v "_JAVA_\|JAVA_TOOL\|bootstrap\|warning: \[options\]\|^[0-9] warning" || true
$BT/d8 --release --min-api 26 --lib $ANDROID_JAR --output $O/dex $(find $O/classes -name '*.class')
cp $O/base.apk $O/unsigned.apk
(cd $O/dex && zip -q -X ../unsigned.apk classes.dex)
$BT/zipalign -f 4 $O/unsigned.apk $O/aligned.apk
[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore -storepass android -keypass android -alias nexus -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Fit3 Nexus" 2>/dev/null
$BT/apksigner sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android --out fit3nexus-0.24.apk $O/aligned.apk
$BT/apksigner verify fit3nexus-0.24.apk && ls -la fit3nexus-0.24.apk
