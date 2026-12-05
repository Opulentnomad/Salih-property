# MangaFold

تطبيق أندرويد مخصص لهواتف Samsung Galaxy Z Fold وبقية الأجهزة القابلة للطي، يضمّن المحرك الأصلي
[elboletaire/manga-downloader](https://github.com/elboletaire/manga-downloader) (Go) كملف تنفيذي دون إعادة كتابة أي كاشط مواقع.

* **التنزيل والمكتبة:** CBZ / CBR / EPUB / PDF / مجلد صور، تصدير إلى مجلد SAF أو `Downloads/MangaDownloader`، مزامنة `series.yaml` بلمسة واحدة، هدف مشاركة `ACTION_SEND`.
* **القارئ المدمج (CBZ + PDF):** صفحتان متقابلتان RTL على الشاشة الداخلية، صفحة واحدة على الشاشة الخارجية مع حفظ الصفحة الحالية، تمرير عمودي (ويبتون)، تكبير بالقرص، حفظ التقدم في Room.
* **الواجهة:** عربي (RTL) وإنجليزي، Material You + وضع OLED.

## البناء

```bash
./scripts/build-go-engine.sh          # يبني libmangadownloader.so (Go 1.26+) إلى app/src/main/jniLibs/arm64-v8a/
gradle :app:assembleDebug             # JDK 17 + Android SDK 35
gradle :app:testDebugUnitTest         # اختبارات الوحدة
```

على GitHub: شغّل **Actions ▸ Build APK** (يمكن تحديد وسم/فرع upstream) ونزّل الملف `MangaFold-arm64-debug.apk` من الـ artifacts.

## ملاحظات تقنية

* المحرك يعمل كعملية فرعية عبر `ProcessBuilder` من `nativeLibraryDir` (لذلك `extractNativeLibs=true` و`useLegacyPackaging=true`).
* ملف Go إضافي `scripts/go-overlay/android_dns.go` يُنسخ إلى نسخة upstream وقت البناء (دون تعديل ملفاتها): أندرويد لا يملك `/etc/resolv.conf`، وبدونه يفشل حلّ DNS في ملفات Go الساكنة (CGO=0).
* المواقع التي تتطلب Chromium/Cloudflare تُكتشف من رسائل المحرك وتظهر لها بطاقة توضيحية؛ الواجهة `CookieBridge` جاهزة لربط WebView مستقبلاً.
* تقدّم التنزيل يُحسب بالفصول من مخرجات المحرك النصية (وضع غير-TTY) — لا يوجد تقدّم لكل صفحة.

## الترخيص

AGPL-3.0 (انظر `LICENSE`) كالمشروع الأصلي. الشكر لمطوري `elboletaire/manga-downloader`.
