# البناء اليدوي (بدون Gradle)

المشروع ده اتبنى على ماكينة صغيرة (معالج واحد، 2 جيجا رام) فاستخدمت سكة بناء يدوية:

1. `aapt2 compile` + `aapt2 link` للموارد والمانيفست مع `android.jar` (platform 34).
2. `javac` لملف R المولّد.
3. Kotlin compiler (kotlin-compiler-embeddable 1.9.24) + Compose compiler plugin 1.5.14.
4. `d8` لتحويل الكلاسات لـclasses.dex.
5. `zipalign` + `apksigner` للتوقيع.

الأوامر في `compile.sh` و`package.sh` في جذر المستودع (بتفترض SDK و JDK و مكتبات Compose على مسارات محددة).
الطريقة القياسية على GitHub Actions هي `./gradlew :app:assembleRelease`.
