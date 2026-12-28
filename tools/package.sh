#!/bin/bash
set -e
export JAVA_HOME=/workspace/jdk; export PATH=$JAVA_HOME/bin:$PATH
SDK=/workspace/sdk; BT=$SDK/build-tools/34.0.0; AJ=$SDK/platforms/android-34/android.jar
OUT=/tmp/build; VNAME=${VNAME:-1.0.0}
find $OUT/classes -name '*.class' > $OUT/classes.txt
JARS=""; for j in $(cat /workspace/libs/keep.txt); do JARS="$JARS /workspace/libs/jars/$j"; done
$BT/d8 --lib $AJ --min-api 26 --release --output $OUT/dex @$OUT/classes.txt $JARS 2>&1 | tail -3
cp $OUT/base.apk $OUT/unsigned.apk
(cd $OUT/dex && zip -q -X $OUT/unsigned.apk classes.dex)
$BT/zipalign -f -p 4 $OUT/unsigned.apk $OUT/aligned.apk
$BT/apksigner sign --ks ${MAWAQIT_KEYSTORE:-release.jks} --ks-pass pass:${KEYSTORE_PASSWORD} --key-pass pass:${KEYSTORE_PASSWORD} --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true --out /workspace/mawaqit-$VNAME.apk $OUT/aligned.apk
$BT/apksigner verify --print-certs /workspace/mawaqit-$VNAME.apk | head -3
ls -la /workspace/mawaqit-$VNAME.apk
echo "PACKAGE OK"
