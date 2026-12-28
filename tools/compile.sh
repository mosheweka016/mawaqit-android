#!/bin/bash
set -e
export JAVA_HOME=/workspace/jdk; export PATH=$JAVA_HOME/bin:$PATH
SDK=/workspace/sdk; BT=$SDK/build-tools/34.0.0; AJ=$SDK/platforms/android-34/android.jar
SRC=/workspace/mawaqit-app/app/src/main; OUT=/tmp/build
VCODE=${VCODE:-1}; VNAME=${VNAME:-1.0.0}
rm -rf $OUT/gen $OUT/classes $OUT/dex
mkdir -p $OUT/gen $OUT/classes $OUT/dex
CP=$AJ
for j in $(cat /workspace/libs/keep.txt); do CP=$CP:/workspace/libs/jars/$j; done
echo "== aapt2 =="
rm -f $OUT/res.zip
$BT/aapt2 compile --dir $SRC/res -o $OUT/res.zip
$BT/aapt2 link -o $OUT/base.apk -I $AJ --manifest $SRC/AndroidManifest.xml $OUT/res.zip --auto-add-overlay -A $SRC/assets --java $OUT/gen --min-sdk-version 26 --target-sdk-version 34 --version-code $VCODE --version-name $VNAME
echo "== R =="
find $OUT/gen -name '*.java' > $OUT/rjava.txt
if [ -s $OUT/rjava.txt ]; then javac -nowarn -source 17 -target 17 -classpath $AJ -d $OUT/classes @$OUT/rjava.txt 2>&1 | grep -v bootstrap || true; fi
echo "== kotlin =="
find $SRC/java -name '*.kt' > $OUT/sources.txt
java -Xmx1100m -cp "/tmp/kce1924.jar:/tmp/reflect.jar:/tmp/trove.jar:/workspace/kotlin/kotlinc/lib/annotations-13.0.jar:/workspace/libs/jars/kotlin-stdlib-1.9.21.jar" \
  org.jetbrains.kotlin.cli.jvm.K2JVMCompiler @$OUT/sources.txt -classpath "$OUT/classes:$CP" \
  -Xplugin=/workspace/libs/compose-compiler-1.5.14.jar -jvm-target 17 -no-stdlib -no-reflect -d $OUT/classes > $OUT/kt.log 2>&1 || true
grep -E ' error: ' $OUT/kt.log | head -20
if grep -qE ' error: ' $OUT/kt.log; then echo "KOTLIN FAILED"; exit 21; fi
echo "COMPILE OK"
