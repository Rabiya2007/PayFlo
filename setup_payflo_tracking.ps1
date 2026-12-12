$ErrorActionPreference = "Stop"
$Root = "D:\PayFlo"
New-Item -ItemType Directory -Path $Root -Force | Out-Null
Set-Location $Root

function Write-Utf8File($RelPath, $Content) {
    $FullPath = Join-Path $Root $RelPath
    $Dir = Split-Path $FullPath -Parent
    if (!(Test-Path $Dir)) { New-Item -ItemType Directory -Path $Dir -Force | Out-Null }
    $Utf8NoBom = New-Object System.Text.UTF8Encoding($false)
    [System.IO.File]::WriteAllText($FullPath, $Content.TrimStart("`r", "`n"), $Utf8NoBom)
}

# 1. .gitignore & GitHub Actions Workflow
Write-Utf8File ".gitignore" @'
*.iml
.gradle
/local.properties
/.idea
.DS_Store
/build
/captures
.externalNativeBuild
.cxx
*.apk
*.aab
'@

Write-Utf8File ".github/workflows/android_apk.yml" @'
name: Build PayFlo Debug APK
on:
  push:
    branches: [ main, master ]
  workflow_dispatch:

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'
      - name: Setup Gradle
        uses: gradle/actions/setup-gradle@v3
        with:
          gradle-version: '8.7'
      - name: Build Debug APK
        run: gradle assembleDebug --stacktrace
      - name: Upload APK
        uses: actions/upload-artifact@v4
        with:
          name: PayFlo-debug-apk
          path: app/build/outputs/apk/debug/*.apk
'@

# 2. Gradle Root Files
Write-Utf8File "settings.gradle" @'
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "PayFlo"
include(":app")
'@

Write-Utf8File "build.gradle" @'
plugins {
    id 'com.android.application' version '8.5.0' apply false
}
'@

Write-Utf8File "gradle.properties" @'
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
android.nonTransitiveRClass=true
'@

Write-Utf8File "app/build.gradle" @'
plugins {
    id 'com.android.application'
}

android {
    namespace 'com.rrworks.payflo'
    compileSdk 34

    defaultConfig {
        applicationId "com.rrworks.payflo"
        minSdk 26
        targetSdk 34
        versionCode 1
        versionName "1.0"
    }

    buildTypes {
        release {
            minifyEnabled false
            proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
        }
    }
    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
}

dependencies {
    implementation 'androidx.appcompat:appcompat:1.7.0'
    implementation 'com.google.android.material:material:1.12.0'
    implementation 'androidx.constraintlayout:constraintlayout:2.1.4'
    implementation 'androidx.biometric:biometric:1.1.0'
    implementation 'androidx.cardview:cardview:1.0.0'
}
'@

Write-Utf8File "app/proguard-rules.pro" @'
# Keep PayFlo classes
-keep class com.rrworks.payflo.** { *; }
'@

# 3. AndroidManifest.xml (Screenshots allowed by default - no FLAG_SECURE; Biometric + Storage permissions included)
Write-Utf8File "app/src/main/AndroidManifest.xml" @'
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.USE_BIOMETRIC" />
    <uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" android:maxSdkVersion="28" />

    <application
        android:allowBackup="false"
        android:icon="@drawable/ic_payflo_emblem"
        android:roundIcon="@drawable/ic_payflo_emblem"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.PayFlo.Dark">

        <activity
            android:name=".LockActivity"
            android:exported="true"
            android:screenOrientation="portrait">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <activity
            android:name=".MainActivity"
            android:exported="false"
            android:screenOrientation="portrait" />

    </application>
</manifest>
'@

# 4. Colors (NO #000000 and NO #FFFFFF anywhere)
Write-Utf8File "app/src/main/res/values/colors.xml" @'
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <!-- DARK MODE: Deep Midnight Indigo & Plum Surfaces + Shining Electric Blue, Amethyst Purple, Fuchsia Pink -->
    <color name="dark_bg">#110E24</color>
    <color name="dark_surface">#1A1636</color>
    <color name="dark_card">#221C47</color>
    <color name="dark_card_alt">#2A2156</color>
    <color name="dark_text_primary">#EDE9FE</color>
    <color name="dark_text_secondary">#B8B0E0</color>
    <color name="electric_blue">#00C4FF</color>
    <color name="amethyst_purple">#B565FF</color>
    <color name="fuchsia_pink">#FF2A85</color>

    <!-- LIGHT MODE: Soft Periwinkle & Lilac Mist Surfaces + Sky Blue, Lavender Purple, Rose/Hot Pink -->
    <color name="light_bg">#EEF2FF</color>
    <color name="light_surface">#E4E8FF</color>
    <color name="light_card">#F5F3FF</color>
    <color name="light_card_alt">#FCE7F3</color>
    <color name="light_text_primary">#1E163B</color>
    <color name="light_text_secondary">#4C3F7A</color>
    <color name="sky_blue">#0EA5E9</color>
    <color name="lavender_purple">#8B5CF6</color>
    <color name="rose_pink">#E11D74</color>
</resources>
'@

# 5. Styles / Themes
Write-Utf8File "app/src/main/res/values/styles.xml" @'
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.PayFlo.Dark" parent="Theme.MaterialComponents.DayNight.NoActionBar">
        <item name="colorPrimary">@color/electric_blue</item>
        <item name="colorSecondary">@color/amethyst_purple</item>
        <item name="android:windowBackground">@color/dark_bg</item>
        <item name="android:statusBarColor">@color/dark_bg</item>
        <item name="android:navigationBarColor">@color/dark_bg</item>
        <item name="android:textColorPrimary">@color/dark_text_primary</item>
        <item name="android:textColorSecondary">@color/dark_text_secondary</item>
    </style>

    <style name="Theme.PayFlo.Light" parent="Theme.MaterialComponents.DayNight.NoActionBar">
        <item name="colorPrimary">@color/sky_blue</item>
        <item name="colorSecondary">@color/lavender_purple</item>
        <item name="android:windowBackground">@color/light_bg</item>
        <item name="android:statusBarColor">@color/light_bg</item>
        <item name="android:navigationBarColor">@color/light_bg</item>
        <item name="android:textColorPrimary">@color/light_text_primary</item>
        <item name="android:textColorSecondary">@color/light_text_secondary</item>
    </style>
</resources>
'@

# 6. Vector Drawables (Star-Compass Emblem, Non-Blue Back Arrow, Ornate Unlock Card, Glass HUD Frames)
Write-Utf8File "app/src/main/res/drawable/ic_payflo_emblem.xml" @'
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="64dp"
    android:height="64dp"
    android:viewportWidth="100"
    android:viewportHeight="100">
    <path
        android:pathData="M50,6 L60,40 L94,50 L60,60 L50,94 L40,60 L6,50 L40,40 Z"
        android:strokeWidth="3.5"
        android:fillColor="#1A1636">
        <aapt:attr name="android:strokeColor">
            <gradient
                android:startX="10"
                android:startY="10"
                android:endX="90"
                android:endY="90"
                android:type="linear">
                <item android:offset="0.0" android:color="#FF2A85" />
                <item android:offset="0.5" android:color="#B565FF" />
                <item android:offset="1.0" android:color="#00C4FF" />
            </gradient>
        </aapt:attr>
    </path>
    <path
        android:pathData="M50,22 A28,28 0 1,0 50,78 A28,28 0 1,0 50,22 Z"
        android:strokeWidth="2.2"
        android:strokeColor="#00C4FF"
        android:fillColor="#00000000" />
    <path
        android:pathData="M50,36 L54,46 L64,50 L54,54 L50,64 L46,54 L36,50 L46,46 Z"
        android:fillColor="#FF2A85" />
</vector>
'@

Write-Utf8File "app/src/main/res/drawable/ic_back_nonblue.xml" @'
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <path
        android:fillColor="#FF2A85"
        android:pathData="M20,11H7.83l5.59,-5.59L12,4l-8,8 8,8 1.41,-1.41L7.83,13H20v-2z" />
</vector>
'@

Write-Utf8File "app/src/main/res/drawable/card_payflo_unlock.xml" @'
<?xml version="1.0" encoding="utf-8"?>
<layer-list xmlns:android="http://schemas.android.com/apk/res/android">
    <item>
        <shape android:shape="rectangle">
            <solid android:color="#131829" />
            <corners android:radius="20dp" />
            <stroke android:width="3dp" android:color="#00C4FF" />
        </shape>
    </item>
    <item android:left="10dp" android:right="10dp" android:top="10dp" android:bottom="10dp">
        <shape android:shape="rectangle">
            <solid android:color="#171E36" />
            <corners android:radius="14dp" />
            <stroke android:width="1.5dp" android:color="#B565FF" />
        </shape>
    </item>
</layer-list>
'@

Write-Utf8File "app/src/main/res/drawable/bg_hud_fancy_dark.xml" @'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <gradient
        android:startColor="#261E52"
        android:endColor="#1A1636"
        android:angle="135" />
    <corners android:radius="18dp" />
    <stroke android:width="1.5dp" android:color="#B565FF" />
</shape>
'@

Write-Utf8File "app/src/main/res/drawable/bg_hud_plain_dark.xml" @'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#1E193D" />
    <corners android:radius="14dp" />
    <stroke android:width="1dp" android:color="#3A316E" />
</shape>
'@

Write-Utf8File "app/src/main/res/drawable/bg_hud_fancy_light.xml" @'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <gradient
        android:startColor="#F5F3FF"
        android:endColor="#FCE7F3"
        android:angle="135" />
    <corners android:radius="18dp" />
    <stroke android:width="1.5dp" android:color="#8B5CF6" />
</shape>
'@

Write-Utf8File "app/src/main/res/drawable/bg_hud_plain_light.xml" @'
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#F5F3FF" />
    <corners android:radius="14dp" />
    <stroke android:width="1dp" android:color="#C4B5FD" />
</shape>
'@

# 7. Multilingual Strings (English, Kannada, Hindi)
Write-Utf8File "app/src/main/res/values/strings.xml" @'
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">PayFlo</string>
    <string name="vault_title">PayFlo Vault ✦</string>
    <string name="vault_sub_create">Create your offline vault password</string>
    <string name="vault_sub_unlock">Enter password or use fingerprint to unlock</string>
    <string name="hint_password">Vault Password</string>
    <string name="hint_confirm">Confirm Password</string>
    <string name="btn_create_enter">Set Password &amp; Enter</string>
    <string name="btn_unlock">Unlock Vault</string>
    <string name="btn_biometric">Fingerprint Unlock</string>
    <string name="card_banner_top">PAYFLO • BUDGET TRACKING</string>
    <string name="card_banner_bottom">FLOW &amp; BALANCE</string>

    <string name="mode_fancy">Fancy ✦</string>
    <string name="mode_plain">Plain</string>
    <string name="snapshot_title">FINANCIAL SNAPSHOT</string>
    <string name="current_balance">Current Balance</string>
    <string name="total_income">Income</string>
    <string name="total_expenses">Expenses</string>
    <string name="calc_note">✦ Calculated from active accounts, excluding internal transfers</string>

    <string name="main_tracking">TRACKING</string>
    <string name="main_tracking_desc">Ledger, Monthly Ring History, Budgets, Accounts, Calendar &amp; PDF Reports</string>
    <string name="main_literacy">LITERACY</string>
    <string name="main_literacy_desc">[SYSTEM] Learning Tracks, Calculators, Codex &amp; Explainers</string>

    <string name="hub_ledger">Money &amp; Ledger Hub</string>
    <string name="hub_ledger_desc">Income, Expenses, Transfers &amp; Splits • ₹</string>
    <string name="hub_monthly">Monthly History &amp; Ring Chart</string>
    <string name="hub_monthly_desc">Month-by-month donut chart &amp; category breakdown</string>
    <string name="hub_budgets">Budgets &amp; Forecast Hub</string>
    <string name="hub_budgets_desc">Category limits, carry-forward &amp; cash forecast</string>
    <string name="hub_accounts">Accounts &amp; Wealth Hub</string>
    <string name="hub_accounts_desc">Cash, Bank, FD/RD, Loans, Cards &amp; Net Worth</string>
    <string name="hub_calendar">Calendar &amp; Bills Hub</string>
    <string name="hub_calendar_desc">Show/Hide calendar, EMI schedules &amp; recurring bills</string>
    <string name="hub_records">Records &amp; PDF Hub</string>
    <string name="hub_records_desc">Import local statement &amp; export offline PDF report</string>

    <string name="tab_expenses">EXPENSES</string>
    <string name="tab_income">INCOME</string>
    <string name="btn_add_entry">+ Add Entry</string>
    <string name="btn_export_pdf">Export Offline PDF Report</string>
    <string name="btn_toggle_cal">Show / Hide Calendar</string>
    <string name="settings_title">Settings</string>
    <string name="toggle_theme">Switch Dark / Light Theme</string>
    <string name="literacy_phase2_note">[SYSTEM ONLINE] Literacy Hubs (Learning Tracks, Calculators, Glossary &amp; Explainers) ready for Phase 2 expansion.</string>
</resources>
'@

Write-Utf8File "app/src/main/res/values-kn/strings.xml" @'
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">PayFlo</string>
    <string name="vault_title">PayFlo ವಾಲ್ಟ್ ✦</string>
    <string name="vault_sub_create">ನಿಮ್ಮ ಆಫ್‌ಲೈನ್ ಪಾಸ್‌ವರ್ಡ್ ರಚಿಸಿ</string>
    <string name="vault_sub_unlock">ಅನ್‌ಲಾಕ್ ಮಾಡಲು ಪಾಸ್‌ವರ್ಡ್ ಅಥವಾ ಫಿಂಗರ್‌ಪ್ರಿಂಟ್ ಬಳಸಿ</string>
    <string name="hint_password">ವಾಲ್ಟ್ ಪಾಸ್‌ವರ್ಡ್</string>
    <string name="hint_confirm">ಪಾಸ್‌ವರ್ಡ್ ದೃಢೀಕರಿಸಿ</string>
    <string name="btn_create_enter">ಪಾಸ್‌ವರ್ಡ್ ಹೊಂದಿಸಿ ಮತ್ತು ಪ್ರವೇಶಿಸಿ</string>
    <string name="btn_unlock">ಅನ್‌ಲಾಕ್ ಮಾಡಿ</string>
    <string name="btn_biometric">ಫಿಂಗರ್‌ಪ್ರಿಂಟ್ ಅನ್‌ಲಾಕ್</string>
    <string name="card_banner_top">PAYFLO • ಬಜೆಟ್ ಟ್ರ್ಯಾಕಿಂಗ್</string>
    <string name="card_banner_bottom">ಹರಿವು ಮತ್ತು ಬ್ಯಾಲೆನ್ಸ್</string>

    <string name="mode_fancy">ಫ್ಯಾನ್ಸಿ ✦</string>
    <string name="mode_plain">ಸರಳ</string>
    <string name="snapshot_title">ಹಣಕಾಸು ಸಾರಾಂಶ</string>
    <string name="current_balance">ಪ್ರಸ್ತುತ ಬ್ಯಾಲೆನ್ಸ್</string>
    <string name="total_income">ಆದಾಯ</string>
    <string name="total_expenses">ವೆಚ್ಚಗಳು</string>
    <string name="calc_note">✦ ಆಂತರಿಕ ವರ್ಗಾವಣೆಗಳನ್ನು ಹೊರತುಪಡಿಸಿ ಲೆಕ್ಕಹಾಕಲಾಗಿದೆ</string>

    <string name="main_tracking">ಟ್ರ್ಯಾಕಿಂಗ್ (TRACKING)</string>
    <string name="main_tracking_desc">ಲೆಡ್ಜರ್, ಮಾಸಿಕ ರಿಂಗ್ ಚಾರ್ಟ್, ಬಜೆಟ್, ಖಾತೆಗಳು, ಕ್ಯಾಲೆಂಡರ್ ಮತ್ತು PDF ವರದಿ</string>
    <string name="main_literacy">ಹಣಕಾಸು ಸಾಕ್ಷರತೆ (LITERACY)</string>
    <string name="main_literacy_desc">[SYSTEM] ಕಲಿಕಾ ವಿಭಾಗಗಳು, ಕ್ಯಾಲ್ಕುಲೇಟರ್‌ಗಳು ಮತ್ತು ಮಾರ್ಗದರ್ಶಿಗಳು</string>

    <string name="hub_ledger">ಹಣ ಮತ್ತು ಲೆಡ್ಜರ್ ಹಬ್</string>
    <string name="hub_ledger_desc">ಆದಾಯ, ವೆಚ್ಚಗಳು, ವರ್ಗಾವಣೆಗಳು • ₹</string>
    <string name="hub_monthly">ಮಾಸಿಕ ಇತಿಹಾಸ ಮತ್ತು ರಿಂಗ್ ಚಾರ್ಟ್</string>
    <string name="hub_monthly_desc">ತಿಂಗಳ ವಿಭಾಗವಾರು ರಿಂಗ್ ಚಾರ್ಟ್ ಮತ್ತು ವೆಚ್ಚದ ವಿವರ</string>
    <string name="hub_budgets">ಬಜೆಟ್ ಮತ್ತು ಮುನ್ಸೂಚನೆ ಹಬ್</string>
    <string name="hub_budgets_desc">ವಿಭಾಗದ ಮಿತಿಗಳು ಮತ್ತು ನಗದು ಮುನ್ಸೂಚನೆ</string>
    <string name="hub_accounts">ಖಾತೆಗಳು ಮತ್ತು ಸಂಪತ್ತು ಹಬ್</string>
    <string name="hub_accounts_desc">ನಗದು, ಬ್ಯಾಂಕ್, FD/RD, ಸಾಲಗಳು ಮತ್ತು ನಿವ್ವಳ ಮೌಲ್ಯ</string>
    <string name="hub_calendar">ಕ್ಯಾಲೆಂಡರ್ ಮತ್ತು ಬಿಲ್‌ಗಳ ಹಬ್</string>
    <string name="hub_calendar_desc">ಕ್ಯಾಲೆಂಡರ್ ತೋರಿಸಿ/ಮರೆಮಾಡಿ, EMI ಮತ್ತು ಬಿಲ್‌ಗಳು</string>
    <string name="hub_records">ದಾಖಲೆಗಳು ಮತ್ತು PDF ಹಬ್</string>
    <string name="hub_records_desc">ಸ್ಟೇಟ್‌ಮೆಂಟ್ ಆಮದು ಮತ್ತು ಆಫ್‌ಲೈನ್ PDF ರಫ್ತು</string>

    <string name="tab_expenses">ವೆಚ್ಚಗಳು</string>
    <string name="tab_income">ಆದಾಯ</string>
    <string name="btn_add_entry">+ ಹೊಸ ದಾಖಲೆ ಸೇರಿಸಿ</string>
    <string name="btn_export_pdf">ಆಫ್‌ಲೈನ್ PDF ವರದಿ ರಫ್ತು ಮಾಡಿ</string>
    <string name="btn_toggle_cal">ಕ್ಯಾಲೆಂಡರ್ ತೋರಿಸಿ / ಮರೆಮಾಡಿ</string>
    <string name="settings_title">ಸೆಟ್ಟಿಂಗ್‌ಗಳು</string>
    <string name="toggle_theme">ಡಾರ್ಕ್ / ಲೈಟ್ ಥೀಮ್ ಬದಲಾಯಿಸಿ</string>
    <string name="literacy_phase2_note">[SYSTEM ONLINE] ಹಣಕಾಸು ಸಾಕ್ಷರತೆ ಹಬ್‌ಗಳು ಹಂತ 2 ರಲ್ಲಿ ಸಿದ್ಧವಾಗಿವೆ.</string>
</resources>
'@

Write-Utf8File "app/src/main/res/values-hi/strings.xml" @'
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">PayFlo</string>
    <string name="vault_title">PayFlo वॉल्ट ✦</string>
    <string name="vault_sub_create">अपना ऑफ़लाइन वॉल्ट पासवर्ड बनाएं</string>
    <string name="vault_sub_unlock">अनलॉक करने के लिए पासवर्ड या फिंगरप्रिंट का उपयोग करें</string>
    <string name="hint_password">वॉल्ट पासवर्ड</string>
    <string name="hint_confirm">पासवर्ड की पुष्टि करें</string>
    <string name="btn_create_enter">पासवर्ड सेट करें और प्रवेश करें</string>
    <string name="btn_unlock">वॉल्ट अनलॉक करें</string>
    <string name="btn_biometric">फिंगरप्रिंट अनलॉक</string>
    <string name="card_banner_top">PAYFLO • बजट ट्रैकिंग</string>
    <string name="card_banner_bottom">प्रवाह और बैलेंस</string>

    <string name="mode_fancy">फैंसी ✦</string>
    <string name="mode_plain">सादा</string>
    <string name="snapshot_title">वित्तीय सारांश</string>
    <string name="current_balance">वर्तमान बैलेंस</string>
    <string name="total_income">आय</string>
    <string name="total_expenses">खर्च</string>
    <string name="calc_note">✦ सक्रिय खातों से गणना की गई, आंतरिक ट्रांसफर को छोड़कर</string>

    <string name="main_tracking">ट्रैकिंग (TRACKING)</string>
    <string name="main_tracking_desc">लेजर, मासिक रिंग चार्ट, बजट, खाते, कैलेंडर और PDF रिपोर्ट</string>
    <string name="main_literacy">वित्तीय साक्षरता (LITERACY)</string>
    <string name="main_literacy_desc">[SYSTEM] लर्निंग ट्रैक्स, कैलकुलेटर और गाइड्स</string>

    <string name="hub_ledger">मनी और लेजर हब</string>
    <string name="hub_ledger_desc">आय, खर्च, ट्रांसफर और स्प्लिट्स • ₹</string>
    <string name="hub_monthly">मासिक इतिहास और रिंग चार्ट</string>
    <string name="hub_monthly_desc">महीने के अनुसार रिंग चार्ट और श्रेणी विवरण</string>
    <string name="hub_budgets">बजट और पूर्वानुमान हब</string>
    <string name="hub_budgets_desc">श्रेणी सीमाएं और नकदी पूर्वानुमान</string>
    <string name="hub_accounts">खाते और संपत्ति हब</string>
    <string name="hub_accounts_desc">नकद, बैंक, FD/RD, लोन, कार्ड और नेट वर्थ</string>
    <string name="hub_calendar">कैलेंडर और बिल हब</string>
    <string name="hub_calendar_desc">कैलेंडर दिखाएं/छिपाएं, EMI और आवर्ती बिल</string>
    <string name="hub_records">रिकॉर्ड्स और PDF हब</string>
    <string name="hub_records_desc">स्टेटमेंट इम्पोर्ट और ऑफ़लाइन PDF एक्सपोर्ट</string>

    <string name="tab_expenses">खर्च</string>
    <string name="tab_income">आय</string>
    <string name="btn_add_entry">+ नई प्रविष्टि जोड़ें</string>
    <string name="btn_export_pdf">ऑफ़लाइन PDF रिपोर्ट एक्सपोर्ट करें</string>
    <string name="btn_toggle_cal">कैलेंडर दिखाएं / छिपाएं</string>
    <string name="settings_title">सेटिंग्स</string>
    <string name="toggle_theme">डार्क / लाइट थीम बदलें</string>
    <string name="literacy_phase2_note">[SYSTEM ONLINE] वित्तीय साक्षरता हब चरण 2 के लिए तैयार हैं।</string>
</resources>
'@

# 8. XML Layouts
# 8a. Lock Screen + One-Time Spinning Card Overlay
Write-Utf8File "app/src/main/res/layout/activity_lock.xml" @'
<?xml version="1.0" encoding="utf-8"?>
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/lockRoot"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@color/dark_bg"
    android:padding="20dp">

    <!-- Language Switcher Top Right -->
    <LinearLayout
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_gravity="top|end"
        android:orientation="horizontal"
        android:background="@drawable/bg_hud_plain_dark"
        android:padding="4dp">

        <TextView
            android:id="@+id/btnLangEn"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:paddingHorizontal="10dp"
            android:paddingVertical="6dp"
            android:text="EN"
            android:textStyle="bold"
            android:textColor="@color/electric_blue" />

        <TextView
            android:id="@+id/btnLangKn"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:paddingHorizontal="10dp"
            android:paddingVertical="6dp"
            android:text="ಕನ್ನಡ"
            android:textStyle="bold"
            android:textColor="@color/amethyst_purple" />

        <TextView
            android:id="@+id/btnLangHi"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:paddingHorizontal="10dp"
            android:paddingVertical="6dp"
            android:text="हिन्दी"
            android:textStyle="bold"
            android:textColor="@color/fuchsia_pink" />
    </LinearLayout>

    <!-- Vault Card -->
    <LinearLayout
        android:id="@+id/vaultCard"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_gravity="center"
        android:orientation="vertical"
        android:padding="24dp"
        android:background="@drawable/bg_hud_fancy_dark">

        <ImageView
            android:layout_width="56dp"
            android:layout_height="56dp"
            android:layout_gravity="center_horizontal"
            android:src="@drawable/ic_payflo_emblem"
            android:contentDescription="@string/app_name" />

        <TextView
            android:id="@+id/tvVaultTitle"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_gravity="center_horizontal"
            android:layout_marginTop="10dp"
            android:text="@string/vault_title"
            android:textSize="22sp"
            android:textStyle="bold"
            android:textColor="@color/dark_text_primary" />

        <TextView
            android:id="@+id/tvVaultSub"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_gravity="center_horizontal"
            android:layout_marginTop="6dp"
            android:text="@string/vault_sub_unlock"
            android:textSize="13sp"
            android:textColor="@color/dark_text_secondary" />

        <EditText
            android:id="@+id/etPassword"
            android:layout_width="match_parent"
            android:layout_height="48dp"
            android:layout_marginTop="18dp"
            android:hint="@string/hint_password"
            android:inputType="textPassword"
            android:paddingHorizontal="14dp"
            android:textColor="@color/dark_text_primary"
            android:textColorHint="@color/dark_text_secondary"
            android:background="@drawable/bg_hud_plain_dark" />

        <EditText
            android:id="@+id/etConfirmPassword"
            android:layout_width="match_parent"
            android:layout_height="48dp"
            android:layout_marginTop="12dp"
            android:hint="@string/hint_confirm"
            android:inputType="textPassword"
            android:paddingHorizontal="14dp"
            android:visibility="gone"
            android:textColor="@color/dark_text_primary"
            android:textColorHint="@color/dark_text_secondary"
            android:background="@drawable/bg_hud_plain_dark" />

        <Button
            android:id="@+id/btnUnlock"
            android:layout_width="match_parent"
            android:layout_height="48dp"
            android:layout_marginTop="18dp"
            android:text="@string/btn_unlock"
            android:textAllCaps="false"
            android:textStyle="bold"
            android:textColor="@color/dark_bg"
            android:backgroundTint="@color/electric_blue" />

        <Button
            android:id="@+id/btnBiometric"
            android:layout_width="match_parent"
            android:layout_height="46dp"
            android:layout_marginTop="10dp"
            android:text="@string/btn_biometric"
            android:textAllCaps="false"
            android:textStyle="bold"
            android:textColor="@color/dark_text_primary"
            android:backgroundTint="@color/amethyst_purple" />
    </LinearLayout>

    <!-- ONE-TIME SPINNING CARD OVERLAY (Appears ONLY between unlock and Home screen) -->
    <FrameLayout
        android:id="@+id/spinCardOverlay"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:visibility="gone"
        android:background="@color/dark_bg">

        <FrameLayout
            android:id="@+id/spinningCardContainer"
            android:layout_width="250dp"
            android:layout_height="350dp"
            android:layout_gravity="center"
            android:background="@drawable/card_payflo_unlock"
            android:padding="18dp">

            <TextView
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_gravity="top|center_horizontal"
                android:layout_marginTop="10dp"
                android:text="@string/card_banner_top"
                android:textSize="11sp"
                android:textStyle="bold"
                android:textColor="@color/electric_blue" />

            <ImageView
                android:layout_width="130dp"
                android:layout_height="130dp"
                android:layout_gravity="center"
                android:src="@drawable/ic_payflo_emblem"
                android:contentDescription="@string/app_name" />

            <TextView
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_gravity="bottom|center_horizontal"
                android:layout_marginBottom="12dp"
                android:text="@string/card_banner_bottom"
                android:textSize="11sp"
                android:textStyle="bold"
                android:textColor="@color/amethyst_purple" />
        </FrameLayout>
    </FrameLayout>
</FrameLayout>
'@

# 8b. Main Activity Layout (Persistent Top Bar + Dynamic Content Container - NO Bottom Bar, NO Drawer)
Write-Utf8File "app/src/main/res/layout/activity_main.xml" @'
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/mainRoot"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:background="@color/dark_bg">

    <!-- PERSISTENT TOP HEADER (Always visible on Home and inside any Hub) -->
    <LinearLayout
        android:id="@+id/persistentTopBar"
        android:layout_width="match_parent"
        android:layout_height="62dp"
        android:orientation="horizontal"
        android:gravity="center_vertical"
        android:paddingHorizontal="14dp">

        <!-- Non-blue Back Arrow (Visible whenever inside TRACKING, LITERACY, Hubs, or Settings) -->
        <ImageButton
            android:id="@+id/btnTopBack"
            android:layout_width="38dp"
            android:layout_height="38dp"
            android:background="@android:color/transparent"
            android:src="@drawable/ic_back_nonblue"
            android:visibility="gone"
            android:contentDescription="Back" />

        <!-- Star-Compass Emblem + PayFlo Title -->
        <ImageView
            android:id="@+id/ivHeaderEmblem"
            android:layout_width="32dp"
            android:layout_height="32dp"
            android:src="@drawable/ic_payflo_emblem"
            android:contentDescription="@string/app_name" />

        <TextView
            android:id="@+id/tvHeaderTitle"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:layout_marginStart="8dp"
            android:text="@string/app_name"
            android:textSize="21sp"
            android:textStyle="bold"
            android:textColor="@color/dark_text_primary" />

        <!-- Fancy / Plain Toggle -->
        <TextView
            android:id="@+id/btnFancyToggle"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:paddingHorizontal="10dp"
            android:paddingVertical="6dp"
            android:text="@string/mode_fancy"
            android:textSize="12sp"
            android:textStyle="bold"
            android:textColor="@color/electric_blue"
            android:background="@drawable/bg_hud_plain_dark" />

        <!-- Language Cycle Chip (EN / ಕ / हि) -->
        <TextView
            android:id="@+id/btnTopLang"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginStart="6dp"
            android:paddingHorizontal="9dp"
            android:paddingVertical="6dp"
            android:text="EN"
            android:textSize="12sp"
            android:textStyle="bold"
            android:textColor="@color/fuchsia_pink"
            android:background="@drawable/bg_hud_plain_dark" />

        <!-- Settings Trigger -->
        <TextView
            android:id="@+id/btnTopSettings"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginStart="6dp"
            android:paddingHorizontal="9dp"
            android:paddingVertical="6dp"
            android:text="⚙"
            android:textSize="14sp"
            android:textColor="@color/amethyst_purple"
            android:background="@drawable/bg_hud_plain_dark" />
    </LinearLayout>

    <!-- Screen Body -->
    <ScrollView
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1"
        android:fillViewport="true">

        <LinearLayout
            android:id="@+id/screenContainer"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="vertical"
            android:padding="16dp" />
    </ScrollView>
</LinearLayout>
'@

# 9. Java Source Files
# 9a. Prefs & Locale / Security Manager
Write-Utf8File "app/src/main/java/com/rrworks/payflo/PayFloPrefs.java" @'
package com.rrworks.payflo;

import android.content.Context;
import android.content.SharedPreferences;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class PayFloPrefs {
    private static final String PREF = "payflo_vault_prefs";
    private final SharedPreferences sp;

    public PayFloPrefs(Context ctx) {
        sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public boolean hasPassword() {
        return sp.contains("pwd_hash");
    }

    public void setPassword(String raw) {
        sp.edit().putString("pwd_hash", sha256(raw)).apply();
    }

    public boolean checkPassword(String raw) {
        String saved = sp.getString("pwd_hash", "");
        return !saved.isEmpty() && saved.equals(sha256(raw));
    }

    public boolean isFancy() {
        return sp.getBoolean("fancy_mode", true);
    }

    public void toggleFancy() {
        sp.edit().putBoolean("fancy_mode", !isFancy()).apply();
    }

    public boolean isDark() {
        return sp.getBoolean("dark_mode", true);
    }

    public void toggleDark() {
        sp.edit().putBoolean("dark_mode", !isDark()).apply();
    }

    public String getLang() {
        return sp.getString("app_lang", "en");
    }

    public void setLang(String code) {
        sp.edit().putString("app_lang", code).apply();
    }

    public void cycleLang() {
        String cur = getLang();
        if ("en".equals(cur)) setLang("kn");
        else if ("kn".equals(cur)) setLang("hi");
        else setLang("en");
    }

    public String getEntriesRaw() {
        return sp.getString("ledger_entries",
                "IN|Salary|65000|2026-12-01;" +
                "EX|Food & Dining|8450|2026-12-04;" +
                "EX|Entertainment & Media|6200|2026-12-06;" +
                "EX|Travel & Transport|4800|2026-12-08;" +
                "EX|Shopping & Clothes|3230|2026-12-10;" +
                "EX|Bills & Subscriptions|2000|2026-12-11");
    }

    public void addEntry(String type, String category, double amount, String date) {
        String current = getEntriesRaw();
        String item = type + "|" + category.replace("|", " ").replace(";", " ") + "|" + (long) amount + "|" + date;
        String updated = current.isEmpty() ? item : item + ";" + current;
        sp.edit().putString("ledger_entries", updated).apply();
    }

    private String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return String.valueOf(input.hashCode());
        }
    }
}
'@

# 9b. Custom Donut / Ring Chart View for Monthly History (Pink, Blue, Purple segments)
Write-Utf8File "app/src/main/java/com/rrworks/payflo/RingChartView.java" @'
package com.rrworks.payflo;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

public class RingChartView extends View {
    private float[] values = new float[]{35f, 25f, 20f, 20f};
    private int[] colors = new int[]{0xFFFF2A85, 0xFFB565FF, 0xFF00C4FF, 0xFFE11D74};
    private String centerLabel = "₹24,680";
    private int textColor = 0xFFEDE9FE;

    public RingChartView(Context context) {
        super(context);
    }

    public void setChartData(float[] vals, int[] cols, String label, int txtColor) {
        if (vals != null && vals.length > 0) this.values = vals;
        if (cols != null && cols.length > 0) this.colors = cols;
        this.centerLabel = label;
        this.textColor = txtColor;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float radius = Math.min(w, h) * 0.36f;
        float stroke = radius * 0.28f;

        RectF oval = new RectF(w / 2f - radius, h / 2f - radius, w / 2f + radius, h / 2f + radius);
        Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeWidth(stroke);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);

        float total = 0f;
        for (float v : values) total += v;
        if (total <= 0f) total = 1f;

        float startAngle = -90f;
        for (int i = 0; i < values.length; i++) {
            float sweep = (values[i] / total) * 360f;
            arcPaint.setColor(colors[i % colors.length]);
            float gap = values.length > 1 ? 5f : 0f;
            canvas.drawArc(oval, startAngle + gap / 2f, Math.max(2f, sweep - gap), false, arcPaint);
            startAngle += sweep;
        }

        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(textColor);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(radius * 0.28f);
        textPaint.setFakeBoldText(true);
        canvas.drawText(centerLabel, w / 2f, h / 2f + (textPaint.getTextSize() * 0.35f), textPaint);
    }
}
'@

# 9c. LockActivity (Password + Biometric + One-Time Spinning Card Transition)
Write-Utf8File "app/src/main/java/com/rrworks/payflo/LockActivity.java" @'
package com.rrworks.payflo;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.core.os.LocaleListCompat;
import java.util.concurrent.Executor;

public class LockActivity extends AppCompatActivity {

    private PayFloPrefs prefs;
    private EditText etPwd, etConfirm;
    private TextView tvSub;
    private Button btnUnlock, btnBio;
    private FrameLayout spinOverlay, spinCard;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        prefs = new PayFloPrefs(this);
        applySavedLocale();
        setTheme(prefs.isDark() ? R.style.Theme_PayFlo_Dark : R.style.Theme_PayFlo_Light);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lock);

        etPwd = findViewById(R.id.etPassword);
        etConfirm = findViewById(R.id.etConfirmPassword);
        tvSub = findViewById(R.id.tvVaultSub);
        btnUnlock = findViewById(R.id.btnUnlock);
        btnBio = findViewById(R.id.btnBiometric);
        spinOverlay = findViewById(R.id.spinCardOverlay);
        spinCard = findViewById(R.id.spinningCardContainer);

        findViewById(R.id.btnLangEn).setOnClickListener(v -> switchLanguage("en"));
        findViewById(R.id.btnLangKn).setOnClickListener(v -> switchLanguage("kn"));
        findViewById(R.id.btnLangHi).setOnClickListener(v -> switchLanguage("hi"));

        if (!prefs.hasPassword()) {
            tvSub.setText(R.string.vault_sub_create);
            etConfirm.setVisibility(View.VISIBLE);
            btnUnlock.setText(R.string.btn_create_enter);
            btnBio.setVisibility(View.GONE);
        }

        btnUnlock.setOnClickListener(v -> handlePasswordAction());
        btnBio.setOnClickListener(v -> triggerBiometric());
    }

    private void applySavedLocale() {
        LocaleListCompat locales = LocaleListCompat.forLanguageTags(prefs.getLang());
        AppCompatDelegate.setApplicationLocales(locales);
    }

    private void switchLanguage(String code) {
        prefs.setLang(code);
        applySavedLocale();
        recreate();
    }

    private void handlePasswordAction() {
        String p1 = etPwd.getText().toString().trim();
        if (p1.length() < 4) {
            Toast.makeText(this, "Enter at least 4 characters", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!prefs.hasPassword()) {
            String p2 = etConfirm.getText().toString().trim();
            if (!p1.equals(p2)) {
                Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show();
                return;
            }
            prefs.setPassword(p1);
            playOneTimeSpinAndOpenHome();
        } else if (prefs.checkPassword(p1)) {
            playOneTimeSpinAndOpenHome();
        } else {
            Toast.makeText(this, "Incorrect password", Toast.LENGTH_SHORT).show();
        }
    }

    private void triggerBiometric() {
        Executor executor = ContextCompat.getMainExecutor(this);
        BiometricPrompt prompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                playOneTimeSpinAndOpenHome();
            }
        });
        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.vault_title))
                .setSubtitle(getString(R.string.btn_biometric))
                .setNegativeButtonText("Cancel")
                .build();
        prompt.authenticate(info);
    }

    // Plays ONCE strictly between unlock and Home screen, then finishes LockActivity so it never reappears inside the app
    private void playOneTimeSpinAndOpenHome() {
        spinOverlay.setVisibility(View.VISIBLE);
        ObjectAnimator spin = ObjectAnimator.ofFloat(spinCard, "rotationY", 0f, 360f);
        spin.setDuration(950);
        spin.setInterpolator(new AccelerateDecelerateInterpolator());
        spin.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                Intent intent = new Intent(LockActivity.this, MainActivity.class);
                startActivity(intent);
                finish();
            }
        });
        spin.start();
    }
}
'@

# 9d. MainActivity (Persistent Top Header + Home [TRACKING & LITERACY only] + Tracking Hubs + Offline PDF Export)
Write-Utf8File "app/src/main/java/com/rrworks/payflo/MainActivity.java" @'
package com.rrworks.payflo;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CalendarView;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.core.os.LocaleListCompat;
import java.io.File;
import java.io.FileOutputStream;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private PayFloPrefs prefs;
    private LinearLayout mainRoot, screenContainer;
    private ImageButton btnTopBack;
    private TextView tvHeaderTitle, btnFancyToggle, btnTopLang, btnTopSettings;

    // Navigation States: HOME, TRACKING_MENU, LITERACY_MENU, HUB_LEDGER, HUB_MONTHLY, HUB_BUDGETS, HUB_ACCOUNTS, HUB_CALENDAR, HUB_RECORDS, SETTINGS
    private String currentScreen = "HOME";
    private boolean monthlyShowExpenses = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        prefs = new PayFloPrefs(this);
        LocaleListCompat locales = LocaleListCompat.forLanguageTags(prefs.getLang());
        AppCompatDelegate.setApplicationLocales(locales);
        setTheme(prefs.isDark() ? R.style.Theme_PayFlo_Dark : R.style.Theme_PayFlo_Light);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mainRoot = findViewById(R.id.mainRoot);
        screenContainer = findViewById(R.id.screenContainer);
        btnTopBack = findViewById(R.id.btnTopBack);
        tvHeaderTitle = findViewById(R.id.tvHeaderTitle);
        btnFancyToggle = findViewById(R.id.btnFancyToggle);
        btnTopLang = findViewById(R.id.btnTopLang);
        btnTopSettings = findViewById(R.id.btnTopSettings);

        applyPaletteToTopBar();

        btnTopBack.setOnClickListener(v -> handleBackNavigation());
        btnFancyToggle.setOnClickListener(v -> {
            prefs.toggleFancy();
            applyPaletteToTopBar();
            renderScreen();
        });
        btnTopLang.setOnClickListener(v -> {
            prefs.cycleLang();
            recreate();
        });
        btnTopSettings.setOnClickListener(v -> navigateTo("SETTINGS"));

        renderScreen();
    }

    private void applyPaletteToTopBar() {
        boolean dark = prefs.isDark();
        boolean fancy = prefs.isFancy();
        mainRoot.setBackgroundColor(ContextCompat.getColor(this, dark ? R.color.dark_bg : R.color.light_bg));
        tvHeaderTitle.setTextColor(ContextCompat.getColor(this, dark ? R.color.dark_text_primary : R.color.light_text_primary));
        btnFancyToggle.setText(fancy ? R.string.mode_fancy : R.string.mode_plain);
        btnFancyToggle.setTextColor(ContextCompat.getColor(this, dark ? R.color.electric_blue : R.color.sky_blue));
        btnFancyToggle.setBackgroundResource(getCardBg());
        btnTopLang.setText(prefs.getLang().toUpperCase(Locale.US));
        btnTopLang.setTextColor(ContextCompat.getColor(this, dark ? R.color.fuchsia_pink : R.color.rose_pink));
        btnTopLang.setBackgroundResource(getCardBg());
        btnTopSettings.setTextColor(ContextCompat.getColor(this, dark ? R.color.amethyst_purple : R.color.lavender_purple));
        btnTopSettings.setBackgroundResource(getCardBg());
    }

    private int getCardBg() {
        if (prefs.isDark()) {
            return prefs.isFancy() ? R.drawable.bg_hud_fancy_dark : R.drawable.bg_hud_plain_dark;
        } else {
            return prefs.isFancy() ? R.drawable.bg_hud_fancy_light : R.drawable.bg_hud_plain_light;
        }
    }

    private int primaryText() {
        return ContextCompat.getColor(this, prefs.isDark() ? R.color.dark_text_primary : R.color.light_text_primary);
    }

    private int secondaryText() {
        return ContextCompat.getColor(this, prefs.isDark() ? R.color.dark_text_secondary : R.color.light_text_secondary);
    }

    private int blueAccent() {
        return ContextCompat.getColor(this, prefs.isDark() ? R.color.electric_blue : R.color.sky_blue);
    }

    private int purpleAccent() {
        return ContextCompat.getColor(this, prefs.isDark() ? R.color.amethyst_purple : R.color.lavender_purple);
    }

    private int pinkAccent() {
        return ContextCompat.getColor(this, prefs.isDark() ? R.color.fuchsia_pink : R.color.rose_pink);
    }

    private void navigateTo(String screen) {
        currentScreen = screen;
        renderScreen();
    }

    private void handleBackNavigation() {
        if (currentScreen.startsWith("HUB_")) {
            navigateTo("TRACKING_MENU");
        } else {
            navigateTo("HOME");
        }
    }

    @Override
    public void onBackPressed() {
        if (!"HOME".equals(currentScreen)) {
            handleBackNavigation();
        } else {
            super.onBackPressed();
        }
    }

    private String formatRupees(long amount) {
        NumberFormat nf = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        nf.setMaximumFractionDigits(0);
        return nf.format(amount);
    }

    private List<String[]> parseEntries() {
        List<String[]> list = new ArrayList<>();
        String raw = prefs.getEntriesRaw();
        if (raw.isEmpty()) return list;
        for (String row : raw.split(";")) {
            String[] parts = row.split("\\|");
            if (parts.length >= 4) list.add(parts);
        }
        return list;
    }

    private void renderScreen() {
        screenContainer.removeAllViews();
        btnTopBack.setVisibility("HOME".equals(currentScreen) ? View.GONE : View.VISIBLE);

        switch (currentScreen) {
            case "HOME":
                renderHome();
                break;
            case "TRACKING_MENU":
                renderTrackingHubList();
                break;
            case "LITERACY_MENU":
                renderLiteracyPlaceholder();
                break;
            case "HUB_LEDGER":
                renderLedgerHub();
                break;
            case "HUB_MONTHLY":
                renderMonthlyRingHub();
                break;
            case "HUB_BUDGETS":
                renderBudgetsHub();
                break;
            case "HUB_ACCOUNTS":
                renderAccountsHub();
                break;
            case "HUB_CALENDAR":
                renderCalendarHub();
                break;
            case "HUB_RECORDS":
                renderRecordsPdfHub();
                break;
            case "SETTINGS":
                renderSettings();
                break;
        }
    }

    // 1. HOME SCREEN: Snapshot + ONLY Two Main Choices (TRACKING & LITERACY)
    private void renderHome() {
        long income = 0, expense = 0;
        for (String[] e : parseEntries()) {
            long val = Long.parseLong(e[2]);
            if ("IN".equals(e[0])) income += val;
            else if ("EX".equals(e[0])) expense += val;
        }
        long balance = income - expense;

        LinearLayout snap = makeCard();
        snap.addView(makeLabel(getString(R.string.snapshot_title), 12, purpleAccent(), true));
        snap.addView(makeLabel(getString(R.string.current_balance) + ": " + formatRupees(balance), 22, primaryText(), true));
        snap.addView(makeLabel(getString(R.string.total_income) + ": " + formatRupees(income) + "   |   " +
                getString(R.string.total_expenses) + ": " + formatRupees(expense), 14, blueAccent(), true));
        snap.addView(makeLabel(getString(R.string.calc_note), 11, secondaryText(), false));
        screenContainer.addView(snap);

        // Option 1: TRACKING
        LinearLayout trackingCard = makeCard();
        trackingCard.addView(makeLabel("✦ " + getString(R.string.main_tracking), 20, blueAccent(), true));
        trackingCard.addView(makeLabel(getString(R.string.main_tracking_desc), 13, secondaryText(), false));
        trackingCard.setOnClickListener(v -> navigateTo("TRACKING_MENU"));
        screenContainer.addView(trackingCard);

        // Option 2: LITERACY
        LinearLayout literacyCard = makeCard();
        literacyCard.addView(makeLabel("✦ " + getString(R.string.main_literacy), 20, pinkAccent(), true));
        literacyCard.addView(makeLabel(getString(R.string.main_literacy_desc), 13, secondaryText(), false));
        literacyCard.setOnClickListener(v -> navigateTo("LITERACY_MENU"));
        screenContainer.addView(literacyCard);
    }

    // 2. TRACKING HUB SELECTOR (All Tracking Hubs inside TRACKING)
    private void renderTrackingHubList() {
        screenContainer.addView(makeLabel("✦ " + getString(R.string.main_tracking), 18, blueAccent(), true));

        addHubCard(R.string.hub_ledger, R.string.hub_ledger_desc, blueAccent(), "HUB_LEDGER");
        addHubCard(R.string.hub_monthly, R.string.hub_monthly_desc, pinkAccent(), "HUB_MONTHLY");
        addHubCard(R.string.hub_budgets, R.string.hub_budgets_desc, purpleAccent(), "HUB_BUDGETS");
        addHubCard(R.string.hub_accounts, R.string.hub_accounts_desc, blueAccent(), "HUB_ACCOUNTS");
        addHubCard(R.string.hub_calendar, R.string.hub_calendar_desc, purpleAccent(), "HUB_CALENDAR");
        addHubCard(R.string.hub_records, R.string.hub_records_desc, pinkAccent(), "HUB_RECORDS");
    }

    private void addHubCard(int titleRes, int descRes, int titleColor, String target) {
        LinearLayout card = makeCard();
        card.addView(makeLabel(getString(titleRes), 17, titleColor, true));
        card.addView(makeLabel(getString(descRes), 13, secondaryText(), false));
        card.setOnClickListener(v -> navigateTo(target));
        screenContainer.addView(card);
    }

    // 2a. Money & Ledger Hub
    private void renderLedgerHub() {
        screenContainer.addView(makeLabel(getString(R.string.hub_ledger), 18, blueAccent(), true));

        LinearLayout form = makeCard();
        EditText etCat = makeInput("Category (e.g. Food, Salary, Rent)");
        EditText etAmt = makeInput("Amount in ₹");
        etAmt.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        form.addView(etCat);
        form.addView(etAmt);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button btnAddEx = makeActionBtn("+ Expense (₹)", pinkAccent());
        Button btnAddIn = makeActionBtn("+ Income (₹)", blueAccent());
        btnAddEx.setOnClickListener(v -> saveEntryFromForm("EX", etCat, etAmt));
        btnAddIn.setOnClickListener(v -> saveEntryFromForm("IN", etCat, etAmt));
        btnRow.addView(btnAddEx);
        btnRow.addView(btnAddIn);
        form.addView(btnRow);
        screenContainer.addView(form);

        for (String[] e : parseEntries()) {
            LinearLayout row = makeCard();
            boolean isIn = "IN".equals(e[0]);
            String prefix = isIn ? "+ " : "- ";
            row.addView(makeLabel(e[1] + " (" + e[3] + ")", 15, primaryText(), true));
            row.addView(makeLabel(prefix + formatRupees(Long.parseLong(e[2])), 15, isIn ? blueAccent() : pinkAccent(), true));
            screenContainer.addView(row);
        }
    }

    private void saveEntryFromForm(String type, EditText etCat, EditText etAmt) {
        String cat = etCat.getText().toString().trim();
        String amtStr = etAmt.getText().toString().trim();
        if (cat.isEmpty() || amtStr.isEmpty()) {
            Toast.makeText(this, "Enter category and ₹ amount", Toast.LENGTH_SHORT).show();
            return;
        }
        prefs.addEntry(type, cat, Double.parseDouble(amtStr), "2026-12-12");
        renderScreen();
    }

    // 2b. Monthly History & Ring Chart Hub (Inspired by Reference Design 1 + Anime HUD)
    private void renderMonthlyRingHub() {
        long total = 0;
        List<String[]> filtered = new ArrayList<>();
        for (String[] e : parseEntries()) {
            if ((monthlyShowExpenses && "EX".equals(e[0])) || (!monthlyShowExpenses && "IN".equals(e[0]))) {
                filtered.add(e);
                total += Long.parseLong(e[2]);
            }
        }

        LinearLayout headerCard = makeCard();
        headerCard.addView(makeLabel("December 2026   •   " + (monthlyShowExpenses ? "- " : "+ ") + formatRupees(total), 18, primaryText(), true));
        screenContainer.addView(headerCard);

        // Ring / Donut Chart
        RingChartView ring = new RingChartView(this);
        LinearLayout.LayoutParams ringLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 520);
        ring.setLayoutParams(ringLp);

        float[] vals = new float[Math.max(1, filtered.size())];
        int[] cols = new int[]{pinkAccent(), purpleAccent(), blueAccent()};
        if (filtered.isEmpty()) {
            vals[0] = 1f;
        } else {
            for (int i = 0; i < filtered.size(); i++) vals[i] = Float.parseFloat(filtered.get(i)[2]);
        }
        ring.setChartData(vals, cols, formatRupees(total), primaryText());
        screenContainer.addView(ring);

        // Expenses / Income Switch Tabs
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        Button tabEx = makeActionBtn(getString(R.string.tab_expenses), monthlyShowExpenses ? pinkAccent() : purpleAccent());
        Button tabIn = makeActionBtn(getString(R.string.tab_income), !monthlyShowExpenses ? blueAccent() : purpleAccent());
        tabEx.setOnClickListener(v -> { monthlyShowExpenses = true; renderScreen(); });
        tabIn.setOnClickListener(v -> { monthlyShowExpenses = false; renderScreen(); });
        tabs.addView(tabEx);
        tabs.addView(tabIn);
        screenContainer.addView(tabs);

        // Category Breakdown Rows
        for (int i = 0; i < filtered.size(); i++) {
            String[] e = filtered.get(i);
            long val = Long.parseLong(e[2]);
            int pct = total > 0 ? (int) ((val * 100) / total) : 0;
            LinearLayout row = makeCard();
            row.addView(makeLabel(e[1] + "  [" + pct + "%]", 15, primaryText(), true));
            row.addView(makeLabel((monthlyShowExpenses ? "- " : "+ ") + formatRupees(val) + "  •  " + e[3], 13, cols[i % cols.length], true));
            screenContainer.addView(row);
        }
    }

    // 2c. Budgets & Forecast Hub
    private void renderBudgetsHub() {
        screenContainer.addView(makeLabel(getString(R.string.hub_budgets), 18, purpleAccent(), true));
        LinearLayout c1 = makeCard();
        c1.addView(makeLabel("Monthly Envelope Budget: ₹30,000", 16, primaryText(), true));
        c1.addView(makeLabel("Status: Active • Carry-forward enabled • Pay-cycle: 1st–31st", 13, blueAccent(), false));
        screenContainer.addView(c1);
    }

    // 2d. Accounts & Wealth Hub
    private void renderAccountsHub() {
        screenContainer.addView(makeLabel(getString(R.string.hub_accounts), 18, blueAccent(), true));
        LinearLayout c1 = makeCard();
        c1.addView(makeLabel("Cash Wallet: ₹4,500  |  Primary Bank: ₹35,820", 15, primaryText(), true));
        c1.addView(makeLabel("FD / Savings Goal: ₹50,000  •  Net Worth Tracked Offline", 13, purpleAccent(), false));
        screenContainer.addView(c1);
    }

    // 2e. Calendar & Bills Hub (with Show / Hide Calendar toggle)
    private void renderCalendarHub() {
        screenContainer.addView(makeLabel(getString(R.string.hub_calendar), 18, purpleAccent(), true));

        Button btnToggle = makeActionBtn(getString(R.string.btn_toggle_cal), blueAccent());
        CalendarView cal = new CalendarView(this);
        cal.setVisibility(View.VISIBLE);
        btnToggle.setOnClickListener(v -> cal.setVisibility(cal.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));

        screenContainer.addView(btnToggle);
        screenContainer.addView(cal);

        LinearLayout bills = makeCard();
        bills.addView(makeLabel("Upcoming EMI & Bills", 15, pinkAccent(), true));
        bills.addView(makeLabel("• Internet & Mobile Plan — ₹999 (Due 15th • Pending)", 13, primaryText(), false));
        screenContainer.addView(bills);
    }

    // 2f. Records & Offline PDF Hub (PDF only - no Excel/CSV)
    private void renderRecordsPdfHub() {
        screenContainer.addView(makeLabel(getString(R.string.hub_records), 18, pinkAccent(), true));

        LinearLayout card = makeCard();
        card.addView(makeLabel("Offline PDF Statement Generator (₹)", 16, primaryText(), true));
        card.addView(makeLabel("Exports your ledger summary directly to Downloads/PayFlo_Report.pdf", 13, secondaryText(), false));

        Button btnPdf = makeActionBtn(getString(R.string.btn_export_pdf), pinkAccent());
        btnPdf.setOnClickListener(v -> exportOfflinePdf());
        card.addView(btnPdf);
        screenContainer.addView(card);
    }

    private void exportOfflinePdf() {
        try {
            PdfDocument doc = new PdfDocument();
            PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
            PdfDocument.Page page = doc.startPage(info);
            Canvas c = page.getCanvas();
            Paint p = new Paint();
            p.setTextSize(18f);
            p.setFakeBoldText(true);
            c.drawText("PayFlo Offline Financial Report (INR)", 40, 50, p);

            p.setTextSize(12f);
            p.setFakeBoldText(false);
            int y = 90;
            for (String[] e : parseEntries()) {
                c.drawText(e[3] + "  |  " + e[0] + "  |  " + e[1] + "  |  Rs. " + e[2], 40, y, p);
                y += 22;
            }
            doc.finishPage(page);

            File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            if (!dir.exists()) dir.mkdirs();
            File out = new File(dir, "PayFlo_Report.pdf");
            FileOutputStream fos = new FileOutputStream(out);
            doc.writeTo(fos);
            doc.close();
            fos.close();
            Toast.makeText(this, "Saved: " + out.getAbsolutePath(), Toast.LENGTH_LONG).show();
        } catch (Exception ex) {
            Toast.makeText(this, "PDF Export Error: " + ex.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    // 3. LITERACY ENTRY (Ready for Phase 2 Solo Leveling Expansion)
    private void renderLiteracyPlaceholder() {
        LinearLayout sysCard = makeCard();
        sysCard.addView(makeLabel("[SYSTEM: LITERACY HUBS]", 18, purpleAccent(), true));
        sysCard.addView(makeLabel(getString(R.string.literacy_phase2_note), 14, primaryText(), false));
        screenContainer.addView(sysCard);
    }

    // 4. SETTINGS SCREEN
    private void renderSettings() {
        screenContainer.addView(makeLabel(getString(R.string.settings_title), 18, purpleAccent(), true));

        Button btnTheme = makeActionBtn(getString(R.string.toggle_theme), blueAccent());
        btnTheme.setOnClickListener(v -> {
            prefs.toggleDark();
            recreate();
        });
        screenContainer.addView(btnTheme);
    }

    // UI Helper Builders
    private LinearLayout makeCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(36, 32, 36, 32);
        card.setBackgroundResource(getCardBg());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, 24);
        card.setLayoutParams(lp);
        return card;
    }

    private TextView makeLabel(String text, int sp, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(sp);
        tv.setTextColor(color);
        tv.setFakeBoldText(bold);
        tv.setPadding(0, 4, 0, 6);
        return tv;
    }

    private EditText makeInput(String hint) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setTextColor(primaryText());
        et.setHintTextColor(secondaryText());
        et.setPadding(24, 20, 24, 20);
        et.setBackgroundResource(getCardBg());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, 16);
        et.setLayoutParams(lp);
        return et;
    }

    private Button makeActionBtn(String text, int bgColor) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(ContextCompat.getColor(this, prefs.isDark() ? R.color.dark_bg : R.color.light_card));
        b.setBackgroundColor(bgColor);
        b.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(6, 8, 6, 8);
        b.setLayoutParams(lp);
        return b;
    }
}
'@

Write-Host "`n[SUCCESS] PayFlo Phase 1 (TRACKING) project generated at D:\PayFlo" -ForegroundColor Cyan
Write-Host "Next steps:" -ForegroundColor Yellow
Write-Host "1. Optional: Place your custom star-compass icon & unlock card image into app\src\main\res\drawable\"
Write-Host "2. Initialize git, commit, and push D:\PayFlo to GitHub to build your APK!"