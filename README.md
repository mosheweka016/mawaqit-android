# مواقيت (Mawaqit) — Android

تطبيق مواقيت الصلاة والقبلة والأذكار والقرآن. كل البيانات محلية على الجهاز، بدون حساب إجباري وبدون سيرفر.

- Kotlin + Jetpack Compose
- package: `com.mstudio.mawaqit`
- minSdk 26 · targetSdk 34
- حساب المواقيت فلكيًا على الجهاز (بدون API): الهيئة المصرية العامة للمساحة افتراضيًا، ومذاهب شافعي/حنفي
- نص القرآن كامل داخل التطبيق (114 سورة · 6236 آية) بخط Amiri
- إشعارات أذان بصوت مخزّن داخل التطبيق (بدون إنترنت)
- SQLite محلي: إعدادات الصلاة، المواقع، التنبيهات، تقدّم الأذكار، المحفوظات، تقدّم القراءة، سجل الصلوات، كاش يومي

## بناء APK

### GitHub Actions (موصى به)
الـworkflow في `.github/workflows/android.yml` يبني APK موقّع لو أضفت الـsecrets:
`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
من غير الـsecrets بيبني APK غير موقّع للتجربة.

### محليًا
```bash
./gradlew :app:assembleRelease
```
أو بطريقة البناء اليدوي بدون Gradle (aapt2 + kotlinc + d8 + apksigner): راجع `tools/README-build.md`.

## الرخصة والمصادر
- نص القرآن: quran-uthmani من alquran.cloud (أصله مشروع تنزيل).
- الخطوط: IBM Plex Sans Arabic وAmiri — رخصة SIL OFL.
- صوت الأذان: تسجيل عام من archive.org.
