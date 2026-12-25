#!/bin/bash
# Needs: apt install aapt apksigner zipalign dalvik-exchange, and ANDROID_JAR (an android.jar, API 34).
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_JAR:?}"
: "${KEY_PASS:?password of signature.p12}"
export KEY_PASS
rm -rf build; mkdir -p build/gen build/classes
aapt2 compile --dir res -o build/res.zip
aapt2 link build/res.zip -I "$ANDROID_JAR" --manifest AndroidManifest.xml --java build/gen -o build/app.zip
javac -nowarn -Xlint:-options --release 8 -encoding UTF-8 -cp "$ANDROID_JAR" -d build/classes $(find src build/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=26 --output=build/classes.dex build/classes
(cd build && zip -q app.zip classes.dex)
zipalign -f 4 build/app.zip build/aligned.apk
# signature.p12 is private and not in git. Keep it: an update must be signed with the same key.
[ -f signature.p12 ] || keytool -genkeypair -keystore signature.p12 -storepass:env KEY_PASS -alias k -keyalg RSA -keysize 2048 -validity 10000 -dname CN=ModesLiberty
apksigner sign --ks signature.p12 --ks-pass env:KEY_PASS --out ModesLiberty.apk build/aligned.apk
apksigner verify --verbose ModesLiberty.apk | head -4
