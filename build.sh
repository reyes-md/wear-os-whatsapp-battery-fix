#!/bin/sh
# Compila "Cerrar WhatsApp" sin Gradle, con las herramientas de Android de los repositorios de Debian/Ubuntu:
#   sudo apt install openjdk-17-jdk-headless android-sdk-platform-23 aapt zipalign apksigner dalvik-exchange
set -e
cd "$(dirname "$0")"
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar
[ -f "$JAR" ] || { echo "Falta $JAR (paquete android-sdk-platform-23)"; exit 1; }

rm -rf out && mkdir -p out/classes out/gen
aapt package -f -m -J out/gen -M AndroidManifest.xml -S res -I "$JAR" -F out/app.unsigned.apk
javac -Xlint:-options -source 8 -target 8 -bootclasspath "$JAR" -classpath "$JAR" -d out/classes \
  out/gen/ar/surface/cerrarwa/R.java src/ar/surface/cerrarwa/*.java
dalvik-exchange --dex --min-sdk-version=26 --output=out/classes.dex out/classes
(cd out && aapt add app.unsigned.apk classes.dex >/dev/null)
zipalign -f 4 out/app.unsigned.apk out/app.aligned.apk

# Clave de firma local (se genera una sola vez; no se sube al repositorio).
[ -f firma.keystore ] || keytool -genkeypair -keystore firma.keystore -alias cerrarwa -keyalg RSA -keysize 2048 \
  -validity 10000 -storepass android -keypass android -dname "CN=Cerrar WhatsApp" >/dev/null 2>&1
apksigner sign --ks firma.keystore --ks-pass pass:android --key-pass pass:android --out cerrar-whatsapp.apk out/app.aligned.apk
apksigner verify cerrar-whatsapp.apk && echo "APK listo: $(pwd)/cerrar-whatsapp.apk"
