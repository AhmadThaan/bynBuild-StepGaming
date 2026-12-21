# Step Gaming

تطبيق أندرويد بلغة Kotlin، كل الشيفرة في ملف واحد:
`app/src/main/java/com/xp/gamezone/MainActivity.kt`

ملفات Gradle بصيغة Groovy (`build.gradle` و`settings.gradle`) ومعها `gradlew`.

## البناء على الكمبيوتر (Android Studio)
1. File > Open واختر مجلد المشروع، وانتظر Gradle Sync.
2. Build > Build APK(s).

## البناء من الهاتف عبر GitHub (مجاني)
1. أنشئ مستودعًا جديدًا في github.com وارفع محتويات المشروع.
2. إن لم يظهر المجلد المخفي `.github`، اضغط Add file > Create new file، واكتب الاسم
   `.github/workflows/build.yml` والصق محتوى الملف الموجود في المشروع.
3. افتح تبويب Actions ثم Build APK ثم Run workflow.
4. بعد انتهاء البناء (بضع دقائق) افتح التشغيلة ونزّل الملف من قسم Artifacts، وهو ملف مضغوط فيه الـ APK.

## ملاحظات صادقة
- التطبيق لا يرفع سرعة المعالج ولا يزيد الإطارات، فأندرويد لا يسمح بذلك للتطبيقات العادية.
- لم يُبنَ المشروع على جهاز حقيقي، فقد تظهر أخطاء بسيطة عند أول بناء. أرسلها لي لأصلحها.

## الإعلانات (Start.io)
- المكتبة: `com.startapp:inapp-sdk:5.0.2` (في `app/build.gradle`).
- معرّف التطبيق: `211104021` (في `AndroidManifest.xml` وفي `MainActivity.kt` عند `STARTIO_APP_ID`).
- التهيئة: `StartAppSDK.init(this, "211104021", false)` بدون وضع اختبار.
- إعلان فيديو بمكافأة قبل تشغيل أي لعبة من «ألعابي»، وإن لم يتوفر إعلان تُفتح اللعبة مباشرة.
- بانر بارتفاع 50dp فوق شريط التنقل في الشاشة الرئيسية.
