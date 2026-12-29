# Commissioner's Court Varanasi 2027 (v3.0) — Android App Project

**[Goodwill Initiative by Adv. Rahul Sharma, Chamber No. 25, Commissioner's Court, Varanasi • Mob. +91 9807394432](https://www.linkedin.com/in/advrahulsharma)**

Complete Android WebView project bundling:
- **Interactive 2027 Court Calendar (Offline)**: Month & Year views, Hearing Diary notes, up to 3 DM Varanasi Local Holidays, `.ics` export
- **Full 365-Day Hindu Panchang (Varanasi, Offline)**: Saka Samvat 1948–1949 & Purnimanta Vikram Samvat 2083–2084 (all 57 gazetted dates verified against UP Govt. Notification No. 705/2026 + daily Varanasi sunrise tithis & Ekadashi/Purnima/Amavasya filter)
- **Expanded Bare Act Reference (96 Provisions, Offline)**: U.P. Revenue Code, 2006 & Rules, 2016, Code of Civil Procedure, 1908, and Limitation Act, 1963
- **Limitation & Working Days Calculator (Offline)**: Sec. 4 closed-court extension + Sec. 12 certified-copy exclusion days
- **Integrated Vaad UP / RCCMS Party-Wise Case Search (Online)**: Direct in-app access to `https://vaad.up.gov.in/Search_Party_Wise.aspx` with WebView cookie/session support and Back-button return

## How to Build the `.apk`

### Option 1: GitHub Actions (Recommended — Works on Phone or PC, Free)
1. Create a new GitHub repository and upload all extracted files (including `.github/workflows/build-apk.yml`).
2. Open the **Actions** tab, select **Build Android APK**, and click **Run workflow**.
3. Download the compiled `CCV-Calendar-2027-debug-apk` artifact, unzip `app-debug.apk`, and install on your Android phone.

### Option 2: Android Studio (Local PC)
1. Unzip this folder and open it in **Android Studio**.
2. Wait for Gradle Sync to finish.
3. Click **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**.
4. Your installable APK will be saved at `app/build/outputs/apk/debug/app-debug.apk`.

## ✨ Built-in Gemini AI Legal Assistant (v11.0.1)
- Dedicated **Gemini AI** tab and bottom-navigation shortcut tailored for UP Revenue Code 2006, UPRC Rules 2016, CPC 1908, and Limitation Act 1963.
- **Bring Your Own Free API Key (BYOK)**: Zero hardcoded keys; each advocate saves their own free Google AI Studio key locally on-device.
- Attach any case from **Case Diary** directly into Gemini AI for drafting appeals, delay condonation applications, stay grounds, or Hindi *Prarthana Patras*.


### What's New in v11.0.1 (Build 48)
- **Adv. Rahul Sharma Goodwill Portrait**: Embedded optimized circular portrait in the Top Header Goodwill Pill and Sidebar Goodwill Card.
- **eCourts Services 2.0 Integration**: Full District & Taluka Courts of India hub (`https://ecourts.gov.in/ecourts2.0/?p=dist_court`) with 16-digit CNR quick-copy launcher, Case Status, Court Orders PDF, Daily Cause List, Caveat Search, Process/Summons Details, High Court Services, and 1-tap Case Diary `eCourts 2.0` date sync.


### What's New in v11.0.1 — New Year 2027 Edition (Build 48)
- **AI Court Pleadings & Drafting Studio (`⚖ Pleadings 2027`)**: Upload any Lower Court Order (PDF or Photo via ML Kit Hindi+English OCR) and instantly draft Objections, Caveats, First/Second Appeals, Revisions, Mutation/Varasat, Stay Applications, Condonation of Delay, Recall/Restoration, or High Court Writs in Court Hindi, English, or Bilingual — via Gemini AI, My Gemini Account, or 100% Offline Instant Court Templates — with live editing, on-device saved drafts, Copy, WhatsApp Share, and Legal-Size Print/PDF.


### What's New in v11.3.0 (Build 52)
- **Android Payment, Subscription & Cryptographic Licensing Setup (`LicenseManager.kt`)**:
  - Same offline **ECDSA P-256** cryptographic licensing engine as the Windows edition — 100% compatible with Adv. Rahul Sharma's private offline key generator (`RajaswaMitra_Private_License_KeyGen.py`), supporting `RM-XXXX-XXXX-XXXX` Android Device IDs, `LIFETIME` / `ANNUAL` / `PRO` plans, `YYYY-MM-DD` expiry, and 24-hour clock-rollback tamper protection.
  - **Free Goodwill Edition Active Today**: `LICENSING_ENABLED = false` by default so advocates use the app 100% free right now. Flip to `true` in `LicenseManager.kt` whenever you want to enable paid subscriptions.
  - Built-in Material 3 **License & Payment Activation Overlay** + **Privacy & Update** tab card with 1-tap **Copy Device ID**, **Pay Online (UPI / Card / NetBanking)** checkout link, **WhatsApp Key Request**, and instant `RM-PRO-...` key verification.
