#!/bin/bash
# Run after build.sh. Needs Maven, a JDK 17+ and ANDROID_JAR = android-all-14-robolectric-10818077.jar (Maven Central).
# test/java/androidx holds stubs for the few androidx.test classes Robolectric needs, as they are only on Google's Maven.
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_JAR:?}"
t=build/test; rm -rf $t; mkdir -p $t/{classes,deps,shots,res/com/android/tools}
[ -f build/cp.txt ] || mvn -q -B -f test/pom.xml dependency:build-classpath -Dmdep.outputFile="$PWD/build/cp.txt"
cp="$(cat build/cp.txt)"
cat > $t/res/com/android/tools/test_config.properties <<P
android_merged_manifest=$PWD/AndroidManifest.xml
android_resource_apk=$PWD/build/app.zip
android_custom_package=fr.libertywidget
P
ln -s "$(realpath "$ANDROID_JAR")" $t/deps/android-all-14-robolectric-10818077.jar
javac -nowarn -encoding UTF-8 -d $t/classes -cp "$cp" $(find src build/gen test/java -name '*.java')
# Widget renderings are written to build/test/shots.
java -Drobolectric.offline=true -Drobolectric.usePreinstrumentedJars=false -Drobolectric.dependency.dir="$PWD/$t/deps" \
  -Dshots="$PWD/$t/shots" -cp "$t/classes:$t/res:test/resources:$cp" \
  org.junit.runner.JUnitCore fr.libertywidget.ProtoTest fr.libertywidget.AppTest
