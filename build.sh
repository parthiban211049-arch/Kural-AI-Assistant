#!/bin/bash
set -eu
sdk=${ANDROID_HOME:-sdk}
bt="$sdk/build-tools/35.0.0"
jar="$sdk/platforms/android-35/android.jar"
mkdir -p out/classes
bash prepare.sh
cp -r clips out/assets/
cp LICENSE.txt NOTICE.txt out/assets/
"$bt/aapt" package -f -M AndroidManifest.xml -S res -I "$jar" -F out/base.apk
if command -v javac >/dev/null; then javac -source 8 -target 8 -classpath "$jar:deps/jna.jar:deps/vosk.jar:deps/tess.jar" -d out/classes *.java
else java -jar "$ECJ" -proc:none -nowarn -1.8 -classpath "$jar:deps/jna.jar:deps/vosk.jar:deps/tess.jar" -d out/classes *.java; fi
"$bt/d8" --min-api 26 --lib "$jar" --output out deps/tess.jar deps/jna.jar deps/vosk.jar $(find out/classes -name '*.class')
(cd out && zip -q base.apk assets/clips/*.pcm classes.dex lib/arm64-v8a/*.so && zip -0q base.apk assets/*.traineddata assets/speech.zip assets/LICENSE.txt assets/NOTICE.txt)
"$bt/zipalign" -f 4 out/base.apk out/align.apk
: "${KS_PASS:?Set KS_PASS}"
export KS_PASS
test -f local.jks || keytool -genkeypair -storepass:env KS_PASS -keypass:env KS_PASS -keystore local.jks -alias kural -keyalg RSA -keysize 3072 -validity 9000 -dname CN=Kural
"$bt/apksigner" sign --ks local.jks --ks-pass env:KS_PASS --out Kural-5.3.apk out/align.apk
"$bt/apksigner" verify --verbose Kural-5.3.apk
