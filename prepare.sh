set -eu
mkdir -p deps out/lib/arm64-v8a
cd deps
fetch(){ test -f "$1" || curl -fLsS "$2" -o "$1"; echo "$3  $1" | sha256sum -c -; }
fetch us.zip https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip 30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498
fetch vosk.aar https://repo.maven.apache.org/maven2/com/alphacephei/vosk-android/0.3.47/vosk-android-0.3.47.aar e3b82bb877753569f5e5f007807e4bc6165c34ba04e772d1df93552af0d27ffa
fetch jna.aar https://repo.maven.apache.org/maven2/net/java/dev/jna/jna/5.13.0/jna-5.13.0.aar 3a03daf5a7212201c3a9b44f734dfc9babb3addcb5cbfa639f9f535e887925c0
for x in vosk jna; do
 unzip -p "$x.aar" classes.jar > "$x.jar"
 unzip -jo "$x.aar" 'jni/arm64-v8a/*' -d ../out/lib/arm64-v8a
done
mkdir -p ../out/assets
cp us.zip ../out/assets/speech.zip
fetch modern.aar https://jitpack.io/com/github/adaptech-cz/Tesseract4Android/tesseract4android/4.9.0/tesseract4android-4.9.0.aar bce5d6413a1a5ae3d7240033fbbc851ba3217d0a08d9769400e17a077f42cb2a
fetch eng.traineddata https://raw.githubusercontent.com/tesseract-ocr/tessdata/4.1.0/eng.traineddata daa0c97d651c19fba3b25e81317cd697e9908c8208090c94c3905381c23fc047
fetch tam.traineddata https://raw.githubusercontent.com/tesseract-ocr/tessdata/4.1.0/tam.traineddata aebae0473d38b9d0f9ce75183b4334830bcabaef80dd0dc0bb502870ed6a1066
unzip -p modern.aar classes.jar >tess.jar
unzip -jo modern.aar 'jni/arm64-v8a/*' -d ../out/lib/arm64-v8a
cp eng.traineddata tam.traineddata ../out/assets/
