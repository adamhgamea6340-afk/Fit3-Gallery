# Fit3 Gallery — تطبيق الهاتف

النسخة المرافقة لساعة Galaxy Fit3.

## الوظائف
- اختيار الصورة من منتقي الصور في أندرويد؛ ويمكن اختيار Samsung Gallery كمصدر.
- قص الصورة مع الحفاظ على أبعاد مناسبة لشاشة الساعة 256×402.
- تحويلها إلى RGB565 بصيغة F3I1.
- إرسالها عبر Bluetooth إلى الساعة في المسار `/user/001.f3i` حتى `/user/012.f3i`.
- شريط يوضح تقدم النقل.

## بناء APK
افتح مجلد `Fit3GalleryPhone` في Android Studio، وانتظر مزامنة Gradle، ثم اختر:
**Build → Build APK(s)**

المتطلبات: JDK 17 أو أحدث وAndroid SDK Platform 35.

لم أرفق APK لأن بيئة البناء الحالية لا تحتوي على Android SDK أو Gradle. المشروع هنا هو كود تطبيق أندرويد قابل للبناء في Android Studio.

## التشغيل
1. اقترن بالساعة من إعدادات Bluetooth.
2. أغلق Galaxy Wearable قبل النقل؛ الساعة عادةً تقبل اتصالًا واحدًا في كل مرة.
3. افتح التطبيق، اختر الساعة، ثم اختر مكان الصورة 01.
4. اختر صورة واضغط «إرسال الصورة إلى الساعة».
5. كرر للصور 02 ثم 03 وهكذا دون تخطي رقم.
6. افتح Fit3 Gallery على الساعة وحرّك الشاشة للتنقل بين الصور.

## حدود النسخة التجريبية
- تنقل صورة واحدة في كل عملية، حتى 12 صورة.
- لا تنقل الصورة تلقائيًا من دون اختيارك.
- تستخدم خدمة RFCOMM وآلية نقل الملفات الموجودة في مشروع Fit3 Manager.
- النقل الفعلي على ساعة حقيقية ما زال يحتاج اختبارًا؛ توثيق المشروع الأصلي يذكر أن اتصال Bluetooth من الهاتف لم يتم التحقق منه على ساعة حقيقية. لذلك لا أضمن نجاح أول تجربة قبل اختبارها على جهازك.

التطبيق لا يفلّش الفيرموير ولا يغيّر ملفات النظام.


## Build without a laptop (GitHub Actions)
The repository includes `.github/workflows/build-apk.yml`. Upload the project contents to a GitHub repository from your phone, then open **Actions → Build Fit3 Gallery APK → Run workflow**. When the run finishes, download the `Fit3-Gallery-Phone-debug` artifact ZIP and extract `app-debug.apk` on your phone.
