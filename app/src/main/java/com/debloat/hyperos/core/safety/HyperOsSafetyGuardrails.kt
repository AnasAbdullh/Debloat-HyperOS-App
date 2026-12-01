package com.debloat.hyperos.core.safety

data class PackageSafetyMetadata(
    val packageName: String,
    val safetyLevel: SafetyLevel,
    val isTracking: Boolean = false,
    val descriptionEn: String,
    val descriptionAr: String,
    val dependencies: String? = null,
    val unsafeConsequenceEn: String? = null,
    val unsafeConsequenceAr: String? = null
)

object HyperOsSafetyGuardrails {

    private val criticalUnsafeMap: Map<String, PackageSafetyMetadata> = listOf(
        PackageSafetyMetadata(
            packageName = "com.xiaomi.finddevice",
            safetyLevel = SafetyLevel.UNSAFE,
            descriptionEn = "Xiaomi Find Device core security daemon linked to Mi Account lock & boot verification.",
            descriptionAr = "خدمة العثور على الجهاز الأساسية المرتبطة بحماية حساب شاومي والتحقق أثناء الإقلاع.",
            dependencies = "Xiaomi Account, Boot integrity check",
            unsafeConsequenceEn = "Removing or disabling Find Device on HyperOS may cause an immediate bootloop requiring a factory reset.",
            unsafeConsequenceAr = "إزالة أو تعطيل خدمة العثور على الجهاز في HyperOS قد يسبب حلقة إقلاع (Bootloop) تتطلب إعادة ضبط المصنع."
        ),
        PackageSafetyMetadata(
            packageName = "com.miui.securitycenter",
            safetyLevel = SafetyLevel.UNSAFE,
            descriptionEn = "HyperOS Security Center managing runtime permissions, battery optimization, and system protection.",
            descriptionAr = "تطبيق الحماية الأساسي في HyperOS المسؤول عن الأذونات والبطارية وحماية النظام.",
            dependencies = "System permissions, Battery saver, App lock",
            unsafeConsequenceEn = "Removing Security Center on HyperOS frequently causes bootloops and breaks permission dialogs and battery management.",
            unsafeConsequenceAr = "إزالة مركز الحماية في HyperOS يسبب غالباً حلقة إقلاع ويعطّل نوافذ الأذونات وإدارة البطارية."
        ),
        PackageSafetyMetadata(
            packageName = "com.android.systemui",
            safetyLevel = SafetyLevel.UNSAFE,
            descriptionEn = "Android System UI responsible for status bar, lock screen, quick settings, and navigation.",
            descriptionAr = "واجهة النظام الأساسية المسؤولة عن شريط الحالة وشاشة القفل والإعدادات السريعة والتنقل.",
            dependencies = "Lock screen, Notification shade, Recents",
            unsafeConsequenceEn = "Removing System UI makes the device completely unusable with a black screen and requires ADB recovery or factory reset.",
            unsafeConsequenceAr = "إزالة واجهة النظام تجعل الجهاز غير قابل للاستخدام تماماً بشاشة سوداء وتتطلب استعادة عبر ADB أو فرمتة."
        ),
        PackageSafetyMetadata(
            packageName = "com.miui.home",
            safetyLevel = SafetyLevel.UNSAFE,
            descriptionEn = "Default HyperOS Home Launcher and Recents/Gesture navigation provider.",
            descriptionAr = "مشغل الواجهة الافتراضي في HyperOS والمسؤول عن الشاشة الرئيسية وإيماءات التنقل.",
            dependencies = "Recents overview, System navigation gestures",
            unsafeConsequenceEn = "Removing the system launcher without an active third-party launcher leaves you without a home screen and breaks HyperOS gestures.",
            unsafeConsequenceAr = "إزالة مشغل النظام دون وجود مشغل بديل يتركك بلا شاشة رئيسية ويعطل إيماءات التنقل."
        ),
        PackageSafetyMetadata(
            packageName = "com.xiaomi.account",
            safetyLevel = SafetyLevel.UNSAFE,
            descriptionEn = "Xiaomi Account authentication service tied to Find Device and system cloud bindings.",
            descriptionAr = "خدمة مصادقة حساب شاومي المرتبطة بخدمة العثور على الجهاز وربط النظام السحابي.",
            dependencies = "Find Device, Mi Cloud, Bootloader unlock status",
            unsafeConsequenceEn = "Removing Xiaomi Account while Find Device is active can lock the device or trigger boot errors after updates.",
            unsafeConsequenceAr = "إزالة حساب شاومي أثناء تفعيل العثور على الجهاز قد تقفل الجهاز أو تسبب أخطاء إقلاع بعد التحديثات."
        ),
        PackageSafetyMetadata(
            packageName = "com.android.providers.settings",
            safetyLevel = SafetyLevel.UNSAFE,
            descriptionEn = "Core Android Settings storage provider for system, secure, and global configuration.",
            descriptionAr = "مزود تخزين إعدادات أندرويد الأساسي لإعدادات النظام والأمان.",
            dependencies = "All system services and Settings app",
            unsafeConsequenceEn = "Removing Settings Storage breaks system boot and causes continuous system process crashes.",
            unsafeConsequenceAr = "إزالة مزود الإعدادات يعطل إقلاع النظام ويسبب انهياراً مستمراً لعمليات النظام."
        ),
        PackageSafetyMetadata(
            packageName = "com.android.phone",
            safetyLevel = SafetyLevel.UNSAFE,
            descriptionEn = "Core Telephony and Cellular Radio service handling calls, SIM state, and mobile data.",
            descriptionAr = "خدمة الاتصال والشبكة الخلوية المسؤولة عن المكالمات وحالة الشريحة وبيانات الهاتف.",
            dependencies = "Cellular network, Calls, SMS, SIM manager",
            unsafeConsequenceEn = "Removing Phone Services disables cellular connectivity, SIM detection, and emergency calling.",
            unsafeConsequenceAr = "إزالة خدمات الهاتف تعطل الاتصال الخلوي والتعرف على الشريحة ومكالمات الطوارئ."
        )
    ).associateBy { it.packageName }

    private val curatedMetadataMap: Map<String, PackageSafetyMetadata> = listOf(
        // ---- Telemetry, Ads & Tracking (RECOMMENDED) ----
        meta("com.miui.msa.global", SafetyLevel.RECOMMENDED, tracking = true,
            en = "MIUI System Ads (MSA) daemon that serves ads inside HyperOS system apps.",
            ar = "خدمة إعلانات النظام المسؤولة عن عرض الإعلانات داخل تطبيقات HyperOS."),
        meta("com.miui.analytics", SafetyLevel.RECOMMENDED, tracking = true,
            en = "Xiaomi telemetry and usage analytics collector running persistently in the background.",
            ar = "خدمة جمع بيانات الاستخدام والتحليلات المستمرة في الخلفية."),
        meta("com.miui.daemon", SafetyLevel.RECOMMENDED, tracking = true,
            en = "Background diagnostic and telemetry logging daemon sending device metrics to Xiaomi.",
            ar = "خدمة تشخيص وتتبع في الخلفية ترسل بيانات أداء الجهاز إلى خوادم شاومي."),
        meta("com.miui.bugreport", SafetyLevel.RECOMMENDED, tracking = true,
            en = "Mi Feedback and bug-report log uploader.",
            ar = "أداة إرسال تقارير الأخطاء وسجلات النظام."),
        meta("com.xiaomi.glgm", SafetyLevel.RECOMMENDED, tracking = true,
            en = "Xiaomi Game Center telemetry and promotion module.",
            ar = "وحدة ترويج وتحليلات مركز الألعاب."),
        meta("com.miui.yellowpage", SafetyLevel.RECOMMENDED, tracking = true,
            en = "Caller ID business directory and promotional yellow pages module.",
            ar = "دليل الصفحات الصفراء التجاري وبيانات المتصل الترويجية."),
        meta("com.miui.miservice", SafetyLevel.RECOMMENDED, tracking = true,
            en = "Xiaomi Services & Feedback telemetry portal.",
            ar = "بوابة خدمات شاومي والملاحظات وجمع التقارير."),
        meta("com.facebook.services", SafetyLevel.RECOMMENDED, tracking = true,
            en = "Pre-installed Facebook background update and analytics stub.",
            ar = "خدمة فيسبوك المثبتة مسبقاً للتحديثات والتحليلات في الخلفية."),
        meta("com.facebook.appmanager", SafetyLevel.RECOMMENDED, tracking = true,
            en = "Pre-installed Facebook silent app installer and updater stub.",
            ar = "مدير تثبيت وتحديث تطبيقات فيسبوك الصامت المثبت مسبقاً."),
        meta("com.facebook.system", SafetyLevel.RECOMMENDED, tracking = true,
            en = "Pre-installed Facebook system helper stub.",
            ar = "مساعد نظام فيسبوك المثبت مسبقاً."),
        meta("com.google.android.feedback", SafetyLevel.RECOMMENDED, tracking = true,
            en = "Google Market Feedback Agent used for crash and usage reporting.",
            ar = "وكيل إرسال ملاحظات وتقارير الأعطال إلى جوجل."),
        meta("com.android.providers.partnerbookmarks", SafetyLevel.RECOMMENDED, tracking = false,
            en = "Pre-loaded carrier/OEM browser bookmarks provider.",
            ar = "مزود الإشارات المرجعية الدعائية المثبتة مسبقاً للمتصفح."),
        meta("com.google.android.printservice.recommendation", SafetyLevel.RECOMMENDED, tracking = false,
            en = "Background printer discovery recommendation service.",
            ar = "خدمة البحث التلقائي عن توصيات الطابعات."),

        // ---- Safe Bloatware & Promotional Apps (RECOMMENDED) ----
        meta("com.miui.compass", SafetyLevel.RECOMMENDED,
            en = "Pre-installed Xiaomi Compass utility.",
            ar = "تطبيق البوصلة المثبت مسبقاً."),
        meta("com.android.fmradio", SafetyLevel.RECOMMENDED,
            en = "Built-in FM Radio app (safe to remove if unused).",
            ar = "تطبيق راديو FM المدمج."),
        meta("com.miui.smarttravel", SafetyLevel.RECOMMENDED,
            en = "Xiaomi Trips travel assistant and itinerary bloat.",
            ar = "تطبيق الرحلات والمساعد السياحي من شاومي."),
        meta("com.micredit.in.gp", SafetyLevel.RECOMMENDED,
            en = "Regional Xiaomi Mi Credit loan & finance app.",
            ar = "تطبيق Mi Credit للخدمات التمويلية الإقليمية."),
        meta("com.micredit.in", SafetyLevel.RECOMMENDED,
            en = "Regional Xiaomi Mi Credit finance service.",
            ar = "خدمة Mi Credit المالية الإقليمية."),
        meta("com.mipay.wallet.id", SafetyLevel.RECOMMENDED,
            en = "Regional Mi Pay wallet app (Indonesia).",
            ar = "محفظة Mi Pay الإقليمية."),
        meta("com.mipay.wallet.in", SafetyLevel.RECOMMENDED,
            en = "Regional Mi Pay wallet app (India).",
            ar = "محفظة Mi Pay الإقليمية."),
        meta("com.xiaomi.payment", SafetyLevel.RECOMMENDED,
            en = "Mi Coin / Xiaomi in-app payment gateway.",
            ar = "بوابة الدفع وعملات Mi Coin داخل تطبيقات شاومي."),
        meta("com.miui.videoplayer", SafetyLevel.RECOMMENDED,
            en = "Mi Video player containing online video feeds and ads.",
            ar = "مشغل فيديو شاومي المتضمن لمحتوى عبر الإنترنت وإعلانات."),
        meta("com.miui.player", SafetyLevel.RECOMMENDED,
            en = "Mi Music player with online streaming promotions.",
            ar = "مشغل موسيقى شاومي المتضمن لعروض البث عبر الإنترنت."),
        meta("com.xiaomi.mipicks", SafetyLevel.RECOMMENDED,
            en = "GetApps Xiaomi app store (safe to remove if using Google Play).",
            ar = "متجر تطبيقات GetApps من شاومي."),
        meta("com.miui.translation.kingsoft", SafetyLevel.RECOMMENDED,
            en = "Kingsoft offline/online translation plugin.",
            ar = "إضافة الترجمة من Kingsoft."),
        meta("com.miui.translation.youdao", SafetyLevel.RECOMMENDED,
            en = "Youdao translation plugin for Chinese/MIUI apps.",
            ar = "إضافة الترجمة من Youdao."),
        meta("com.miui.translation.xmcloud", SafetyLevel.RECOMMENDED,
            en = "Xiaomi cloud translation engine.",
            ar = "محرك الترجمة السحابي من شاومي."),
        meta("com.miui.translationservice", SafetyLevel.RECOMMENDED,
            en = "MIUI text selection translation service.",
            ar = "خدمة الترجمة المدمجة عند تحديد النصوص."),
        meta("cn.wps.xiaomi.abroad.lite", SafetyLevel.RECOMMENDED,
            en = "Mi Doc Viewer (WPS Office OEM lite edition).",
            ar = "عارض المستندات المدمج (نسخة WPS من شاومي)."),
        meta("com.xiaomi.mirecycle", SafetyLevel.RECOMMENDED,
            en = "Xiaomi device trade-in and recycling promo app.",
            ar = "تطبيق استبدال وإعادة تدوير الأجهزة الترويجي."),
        meta("com.miui.cleanmaster", SafetyLevel.RECOMMENDED,
            en = "MIUI Cleaner module powered by Clean Master.",
            ar = "أداة التنظيف من شاومي."),
        meta("com.miui.cleaner", SafetyLevel.RECOMMENDED,
            en = "Global MIUI Cleaner utility.",
            ar = "تطبيق التنظيف العالمي من شاومي."),
        meta("com.miui.android.fashiongallery", SafetyLevel.RECOMMENDED,
            en = "Lock-screen Wallpaper Carousel delivering promotional lock-screen stories.",
            ar = "منصة خلفيات شاشة القفل المتغيرة والمحتوى الإعلاني."),
        meta("com.xiaomi.midrop", SafetyLevel.RECOMMENDED,
            en = "ShareMe / Mi Drop wireless file transfer app.",
            ar = "تطبيق ShareMe لنقل الملفات لاسلكياً."),
        meta("com.miui.userguide", SafetyLevel.RECOMMENDED,
            en = "Built-in HyperOS User Guide manual.",
            ar = "دليل المستخدم المدمج لنظام HyperOS."),
        meta("com.sohu.inputmethod.sogou.xiaomi", SafetyLevel.RECOMMENDED,
            en = "Pre-installed Sogou Chinese keyboard.",
            ar = "لوحة مفاتيح Sogou الصينية المثبتة مسبقاً."),
        meta("com.iflytek.inputmethod.miui", SafetyLevel.RECOMMENDED,
            en = "Pre-installed iFlytek Chinese keyboard.",
            ar = "لوحة مفاتيح iFlytek الصينية المثبتة مسبقاً."),
        meta("com.xiaomi.barrage", SafetyLevel.RECOMMENDED,
            en = "Floating Danmaku barrage notification comments overlay.",
            ar = "ميزة التعليقات العائمة فوق الإشعارات."),
        meta("com.android.browser", SafetyLevel.RECOMMENDED,
            en = "Pre-installed Xiaomi Browser with news feed and ads.",
            ar = "متصفح شاومي الافتراضي المتضمن لأخبار وإعلانات."),
        meta("com.mi.globalbrowser", SafetyLevel.RECOMMENDED,
            en = "Mi Browser Global edition with news feed and ads.",
            ar = "متصفح شاومي العالمي المتضمن لأخبار وإعلانات."),
        meta("com.mi.appfinder", SafetyLevel.RECOMMENDED,
            en = "Xiaomi App Finder recommendation stub.",
            ar = "أداة اقتراحات والبحث عن التطبيقات."),
        meta("com.google.android.apps.podcasts", SafetyLevel.RECOMMENDED,
            en = "Discontinued Google Podcasts app.",
            ar = "تطبيق Google Podcasts المتوقف."),
        meta("com.google.android.apps.tachyon", SafetyLevel.RECOMMENDED,
            en = "Google Meet / Duo video calling client.",
            ar = "تطبيق Google Meet / Duo لمكالمات الفيديو."),
        meta("com.google.android.talk", SafetyLevel.RECOMMENDED,
            en = "Legacy Google Hangouts stub.",
            ar = "تطبيق Google Hangouts القديم."),
        meta("com.google.android.videos", SafetyLevel.RECOMMENDED,
            en = "Google TV / Play Movies & TV app.",
            ar = "تطبيق Google TV للأفلام."),
        meta("com.google.android.music", SafetyLevel.RECOMMENDED,
            en = "Legacy Google Play Music stub.",
            ar = "تطبيق Google Play Music القديم."),
        meta("com.google.android.apps.subscriptions.red", SafetyLevel.RECOMMENDED,
            en = "Google One cloud storage & backup management app.",
            ar = "تطبيق Google One لإدارة التخزين السحابي."),
        meta("com.google.android.youtube", SafetyLevel.RECOMMENDED,
            en = "YouTube client (safe to remove if using an alternative client).",
            ar = "تطبيق يوتيوب الرسمي."),
        meta("com.google.android.apps.youtube.music", SafetyLevel.RECOMMENDED,
            en = "YouTube Music streaming app.",
            ar = "تطبيق YouTube Music."),

        // ---- Advanced / Feature-Impacting Services (ADVANCED) ----
        meta("com.xiaomi.joyose", SafetyLevel.ADVANCED, tracking = true,
            en = "Game optimization, thermal throttling, and cloud gaming telemetry daemon. Removing may affect game FPS scheduling.",
            ar = "خدمة تحسين الألعاب وإدارة الحرارة والبيانات. إزالتها قد تؤثر على ضبط أداء الألعاب.",
            deps = "Game Turbo performance profiles"),
        meta("com.miui.cloudservice", SafetyLevel.ADVANCED,
            en = "Xiaomi Cloud core service powering Gallery, Contacts, and Notes cloud sync.",
            ar = "خدمة Xiaomi Cloud الأساسية لمزامنة المعرض وجهات الاتصال والملاحظات.",
            deps = "Mi Cloud Sync, Mi Cloud Backup"),
        meta("com.miui.cloudbackup", SafetyLevel.ADVANCED,
            en = "Xiaomi Cloud device settings and home screen backup service.",
            ar = "خدمة النسخ الاحتياطي السحابي لإعدادات الجهاز والشاشة الرئيسية.",
            deps = "Xiaomi Cloud Service"),
        meta("com.miui.micloudsync", SafetyLevel.ADVANCED,
            en = "Xiaomi Cloud data synchronization engine.",
            ar = "محرك مزامنة البيانات مع سحابة شاومي.",
            deps = "Xiaomi Cloud Service"),
        meta("com.miui.mishare.connectivity", SafetyLevel.ADVANCED,
            en = "Mi Share high-speed peer-to-peer file sharing service.",
            ar = "خدمة Mi Share للمشاركة السريعة للملفات بين الأجهزة."),
        meta("com.mi.android.globalFileexplorer", SafetyLevel.ADVANCED,
            en = "Xiaomi File Manager (safe to remove only if you have another file manager installed).",
            ar = "مدير ملفات شاومي (أزِله فقط عند وجود مدير ملفات بديل)."),
        meta("com.miui.hybrid", SafetyLevel.ADVANCED,
            en = "Xiaomi Quick Apps runtime for running instant apps without installation.",
            ar = "بيئة تشغيل التطبيقات الفورية (Quick Apps)."),
        meta("com.miui.hybrid.accessory", SafetyLevel.ADVANCED,
            en = "Supporting plugin for Xiaomi Quick Apps runtime.",
            ar = "إضافة مساعدة لتشغيل التطبيقات الفورية."),
        meta("com.mi.android.globalminusscreen", SafetyLevel.ADVANCED,
            en = "HyperOS App Vault (-1 home screen panel).",
            ar = "شاشة App Vault الجانبية في الواجهة الرئيسية."),
        meta("com.miui.notes", SafetyLevel.ADVANCED,
            en = "Pre-installed Xiaomi Notes & To-Do app.",
            ar = "تطبيق الملاحظات وقوائم المهام من شاومي."),
        meta("com.miui.weather2", SafetyLevel.ADVANCED,
            en = "Xiaomi Weather app & home screen clock weather data provider.",
            ar = "تطبيق الطقس ومزود بيانات الطقس لودجت الساعة."),
        meta("com.mi.health", SafetyLevel.ADVANCED,
            en = "Mi Health step counter and fitness tracker.",
            ar = "تطبيق Mi Health لتتبع الخطوات واللياقة."),
        meta("com.mi.healthglobal", SafetyLevel.ADVANCED,
            en = "Mi Fitness (Global) wearable & health sync app.",
            ar = "تطبيق Mi Fitness العالمي للساعات والصحة."),
        meta("com.xiaomi.smarthome", SafetyLevel.ADVANCED,
            en = "Xiaomi Home smart IoT device controller.",
            ar = "تطبيق Mi Home للتحكم بأجهزة المنزل الذكي."),
        meta("com.miui.voiceassist", SafetyLevel.ADVANCED,
            en = "XiaoAi / Mi AI voice assistant.",
            ar = "المساعد الصوتي Mi AI / XiaoAi."),
        meta("com.mi.liveassistant", SafetyLevel.ADVANCED,
            en = "Xiaomi AI Live Assistant service.",
            ar = "خدمة المساعد المباشر بالذكاء الاصطناعي."),
        meta("com.xiaomi.mibrain.speech", SafetyLevel.ADVANCED,
            en = "XiaoAi speech recognition engine.",
            ar = "محرك التعرف على الكلام من شاومي."),
        meta("com.milink.service", SafetyLevel.ADVANCED,
            en = "MiLink wireless screen casting and cross-device media projection.",
            ar = "خدمة MiLink للبث اللاسلكي وربط الشاشات."),
        meta("com.microsoft.appmanager", SafetyLevel.ADVANCED,
            en = "Link to Windows (Phone Link) integration service.",
            ar = "خدمة الربط مع ويندوز (Link to Windows)."),
        meta("com.microsoft.deviceintegrationservice", SafetyLevel.ADVANCED,
            en = "Microsoft cross-device clipboard and continuity service.",
            ar = "خدمة مايكروسوفت لمزامنة الحافظة واستمرارية العمل بين الأجهزة."),
        meta("com.microsoftsdk.crossdeviceservicebroker", SafetyLevel.ADVANCED,
            en = "Microsoft Cross-Device Service Broker.",
            ar = "وسيط خدمات مايكروسوفت عبر الأجهزة."),
        meta("com.tencent.soter.soterserver", SafetyLevel.ADVANCED,
            en = "Tencent SOTER biometric payment authentication service (used by WeChat/QQ Pay).",
            ar = "خدمة المصادقة الحيوية للدفع عبر WeChat و QQ."),
        meta("com.android.chrome", SafetyLevel.ADVANCED,
            en = "Google Chrome browser (also acts as WebView provider on some ROMs — keep another browser/WebView).",
            ar = "متصفح Google Chrome (تأكد من وجود متصفح وموفر WebView بديل قبل إزالته)."),
        meta("com.google.android.googlequicksearchbox", SafetyLevel.ADVANCED,
            en = "Google App, Discover feed, and Google Assistant trigger.",
            ar = "تطبيق جوجل الرئيسي وموجز الأخبار ومساعد جوجل."),
        meta("com.google.android.apps.photos", SafetyLevel.ADVANCED,
            en = "Google Photos cloud gallery and backup client.",
            ar = "تطبيق صور جوجل والنسخ الاحتياطي السحابي."),
        meta("com.google.android.apps.wellbeing", SafetyLevel.ADVANCED,
            en = "Digital Wellbeing screen-time and focus mode dashboard.",
            ar = "لوحة الرفاهية الرقمية ومؤقت التطبيقات."),
        meta("com.google.android.marvin.talkback", SafetyLevel.ADVANCED,
            en = "Android Accessibility Suite / TalkBack screen reader.",
            ar = "حزمة أدوات إمكانية الوصول وقارئ الشاشة TalkBack."),
        meta("com.google.android.apps.maps", SafetyLevel.ADVANCED,
            en = "Google Maps navigation client.",
            ar = "تطبيق خرائط جوجل للملاحة."),
        meta("com.google.android.gm", SafetyLevel.ADVANCED,
            en = "Gmail email client.",
            ar = "تطبيق البريد الإلكتروني Gmail."),
        meta("com.google.android.projection.gearhead", SafetyLevel.ADVANCED,
            en = "Android Auto car infotainment bridge.",
            ar = "خدمة Android Auto للربط مع شاشات السيارات."),
        meta("com.google.android.healthconnect.controller", SafetyLevel.ADVANCED,
            en = "Android Health Connect data sharing hub.",
            ar = "مركز Health Connect لمزامنة البيانات الصحية."),

        // ---- Expert / Core Integrations (EXPERT) ----
        meta("com.miui.global.packageinstaller", SafetyLevel.EXPERT,
            en = "HyperOS Package Installer with security scan & ad recommendations. Replacing requires enabling AOSP package installer or installing APKs via ADB.",
            ar = "مثبت حزم HyperOS المتضمن لفحص الأمان. إزالته قد تمنع تثبيت ملفات APK يدوياً ما لم يتوفر مثبت بديل.",
            deps = "Manual APK sideloading"),
        meta("com.mi.webkit.core", SafetyLevel.EXPERT,
            en = "Xiaomi WebView engine used by built-in MIUI/HyperOS web panels.",
            ar = "محرك WebView من شاومي المستخدم في صفحات الويب داخل تطبيقات النظام.",
            deps = "In-app web views in HyperOS"),
        meta("com.android.providers.downloads.ui", SafetyLevel.EXPERT,
            en = "System Downloads manager UI (shows ads in HyperOS, but handles system file download progress).",
            ar = "واجهة مدير التنزيلات في النظام؛ إزالتها تخفي تطبيق التنزيلات الافتراضي.",
            deps = "System DownloadManager UI"),
        meta("com.xiaomi.simactivate.service", SafetyLevel.EXPERT,
            en = "Xiaomi SIM Activation service used for Mi Message, Cloud SMS sync, and carrier verification.",
            ar = "خدمة تفعيل شريحة الاتصال الخاصة بمزامنة الرسائل السحابية من شاومي.",
            deps = "Mi Cloud SMS & Call history sync")
    ).associateBy { it.packageName }

    fun isCriticalUnsafe(packageName: String): Boolean = criticalUnsafeMap.containsKey(packageName)

    fun resolveSafetyLevel(packageName: String, candidate: SafetyLevel? = null): SafetyLevel {
        if (criticalUnsafeMap.containsKey(packageName)) {
            return SafetyLevel.UNSAFE
        }
        return curatedMetadataMap[packageName]?.safetyLevel ?: candidate ?: SafetyLevel.UNKNOWN
    }

    fun getMetadata(packageName: String): PackageSafetyMetadata? {
        return criticalUnsafeMap[packageName] ?: curatedMetadataMap[packageName]
    }

    fun isTracking(packageName: String): Boolean {
        return curatedMetadataMap[packageName]?.isTracking == true
    }

    fun isXiaomiPackage(packageName: String): Boolean {
        return packageName.contains("miui", ignoreCase = true) ||
            packageName.contains("xiaomi", ignoreCase = true) ||
            packageName.startsWith("com.mi.") ||
            packageName.startsWith("com.milink") ||
            packageName.startsWith("com.mipay") ||
            packageName.startsWith("com.micredit") ||
            packageName.startsWith("cn.wps.xiaomi")
    }

    fun isGooglePackage(packageName: String): Boolean {
        return packageName.startsWith("com.google.") || packageName == "com.android.chrome"
    }

    fun findUnsafeTargets(packageNames: Collection<String>): List<PackageSafetyMetadata> {
        return packageNames.mapNotNull { pkg ->
            val resolved = resolveSafetyLevel(pkg)
            if (resolved == SafetyLevel.UNSAFE) {
                criticalUnsafeMap[pkg] ?: PackageSafetyMetadata(
                    packageName = pkg,
                    safetyLevel = SafetyLevel.UNSAFE,
                    descriptionEn = "Critical system package.",
                    descriptionAr = "حزمة نظام حرجة.",
                    unsafeConsequenceEn = "Removing this package may destabilize HyperOS or prevent booting.",
                    unsafeConsequenceAr = "إزالة هذه الحزمة قد تسبب عدم استقرار النظام أو فشل الإقلاع."
                )
            } else {
                null
            }
        }
    }

    private fun meta(
        pkg: String,
        level: SafetyLevel,
        tracking: Boolean = false,
        en: String,
        ar: String,
        deps: String? = null
    ) = PackageSafetyMetadata(
        packageName = pkg,
        safetyLevel = level,
        isTracking = tracking,
        descriptionEn = en,
        descriptionAr = ar,
        dependencies = deps
    )
}
