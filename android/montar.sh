#!/bin/bash
# Precisa de: aapt, dalvik-exchange, zipalign, apksigner, libandroid-23-java e JDK (Ubuntu). A chave.jks e a senha ficam fora do repositorio.
set -e; cd "$(dirname "$0")"; J=/usr/lib/android-sdk/platforms/android-23/android.jar; O=out; rm -rf $O; mkdir -p $O/c $O/gen
aapt package -f -J $O/gen -M AndroidManifest.xml -S res -A assets -I $J -0 arsc -F $O/a.apk
javac -encoding UTF-8 -nowarn -source 8 -target 8 -bootclasspath $J -d $O/c $(find src $O/gen -name '*.java') 2>&1 | grep -v warning || true
dalvik-exchange --dex --min-sdk-version=23 --output=$O/classes.dex $O/c
(cd $O && zip -q a.apk classes.dex); zipalign -f -p 4 $O/a.apk $O/b.apk
apksigner sign --ks chave.jks --ks-pass pass:${SENHA:-nathoca} --min-sdk-version 23 --out Nathoca.apk $O/b.apk; rm -f Nathoca.apk.idsig
