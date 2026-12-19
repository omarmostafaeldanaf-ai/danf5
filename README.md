# تطبيق الدنف — بناء ملف APK عبر GitHub

المشروع جاهز بالكامل لبناء ملف التثبيت (**APK**) تلقائياً باستخدام **GitHub Actions** دون الحاجة لتثبيت Android Studio على جهازك.

## خطوات بناء وتحميل الـ APK عبر GitHub

1. ارفع ملفات المشروع إلى مستودع على **GitHub** (على فرع `main` أو `master`).
2. افتح تبويب **Actions** في صفحة المستودع على GitHub.
3. سيبدأ سير العمل **`Build Android APK`** تلقائياً عند كل `push`، أو يمكنك تشغيله يدوياً من **`Run workflow`**.
4. بعد انتهاء البناء بنجاح (خلال دقائق)، انزل إلى قسم **Artifacts** أسفل صفحة التشغيل وحمّل:
   - **`AlDanaf-debug-apk`** ← ملف `AlDanaf-debug.apk` جاهز للتثبيت المباشر على أي هاتف أندرويد.

## بناء نسخة Release بتوقيع خاص (اختياري)

لبناء `AlDanaf-release.apk` بمفتاح توقيع دائم خاص بك:
1. أنشئ ملف مفتاح (`my-upload-key.jks`) بالـ `alias` المسمى `upload` وحوّله إلى Base64.
2. من إعدادات المستودع (**Settings → Secrets and variables → Actions**)، أضف المتغيرات التالية:
   - `KEYSTORE_BASE64`: محتوى ملف `.jks` بصيغة Base64.
   - `STORE_PASSWORD`: كلمة مرور الـ keystore.
   - `KEY_PASSWORD`: كلمة مرور المفتاح.
3. شغّل الـ workflow واختر `release` أو `both`، أو ادفع وسم إصدار مثل `v1.0.0` ليتم نشر الـ APK تلقائياً في **GitHub Releases**.
