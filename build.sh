#!/bin/bash
set -eu
sdk=${ANDROID_HOME:?}
export PATH="$sdk/build-tools/35.0.0:$PATH"
jar="$sdk/platforms/android-35/android.jar"
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
mkdir "$out/classes" "$out/assets"
cp -r src/main/assets/. "$out/assets/"
rm -rf "$out/assets/PPSSPP"
python3 -m zipfile -e native/prebuilt/ppsspp-assets.zip "$out/assets"
aapt2 compile --no-crunch --dir src/main/res -o "$out/resources.zip"
sed "s/<manifest /<manifest package=\"${LAB_PACKAGE:-com.markys.arena.lab}\" /" src/main/AndroidManifest.xml > "$out/AndroidManifest.xml"
aapt2 link -A "$out/assets" -I "$jar" --manifest "$out/AndroidManifest.xml" --min-sdk-version 26 --target-sdk-version 35 --version-code 28 --version-name 1.0.9 -o "$out/raw.apk" "$out/resources.zip"
java -jar "${ECJ:?}" -8 -proc:none -classpath "$jar" -d "$out/classes" src/main/java/*.java
d8 --min-api 26 --lib "$jar" --output "$out" $(find "$out/classes" -name '*.class')
cp -r src/main/jniLibs "$out/lib"
for f in native/prebuilt/*.so.gz;do gzip -dc "$f" > "$out/lib/arm64-v8a/$(basename "$f" .gz)";done
for f in native/prebuilt/*.so.gz.part00;do base=$(basename "$f" .so.gz.part00);cat native/prebuilt/"$base".so.gz.part* | gzip -dc > "$out/lib/arm64-v8a/$base.so";done
(cd "$out"; zip -qr raw.apk classes.dex lib; zipalign -f 4 raw.apk aligned.apk)
key=${TEST_KEY:-"$HOME/.markys-test.jks"}
if [ ! -f "$key" ];then keytool -genkeypair -alias test -keystore "$key" -storepass android -keypass android -keyalg RSA -validity 3650 -dname CN=MarkysTest;fi
apksigner sign --ks "$key" --ks-pass pass:android --out MARKYS-Arena-1.0.9.apk "$out/aligned.apk"
apksigner verify --verbose MARKYS-Arena-1.0.9.apk

