# Daf3a — Digital Wallet Application

An Android digital wallet prototype built in **Kotlin** with an **Agentic AI Assistant (Gemini)** and a standalone **Flutter Spending Insights** companion app, developed for the **Mobile Computing** course (**Team 30**) at the **Faculty of Computer and Information Sciences, Ain Shams University**, supervised by **Dr. Soha Hussien**.

📄 **Project Abstract:** [Daf3a_ACM_Abstract.pdf](./Daf3a_ACM_Abstract.pdf)

---

## Overview

**Daf3a** demonstrates how modern mobile computing concepts—reactive Jetpack Compose UI, Room local persistence, persistent sessions, background polling, two-factor authentication, Android system intents, LLM-powered agentic app control, cross-platform Flutter companion integration, and JUnit + Mockito unit testing—fit together in a cohesive mobile ecosystem.

> **Note:** Daf3a is a local course prototype. Account balances and transfers are stored on-device using Room (SQLite), and external mobile wallet transfers are simulated locally without connecting to a live payment gateway.

---

## Features

### Core Android Digital Wallet (Phase I)
* **Registration & Login (`AuthService` + `MainActivity`):** Supports account creation and sign-in with Egyptian mobile number validation (`010`/`011`/`012`/`015`, 11 digits) and duplicate username/phone checks.
* **Two-Factor Authentication (2FA / OTP):** Protects registration, login, and money transfers using OTP generation and verification (`OtpManager`, `SmsHelper`, and `TwoFactorAuthDialog`).
* **Persistent Sessions:** Keeps users signed in across app launches via `SessionManager` (`SharedPreferences`).
* **Home Dashboard & Balance Recharge:** Displays the current balance, quick navigation actions, and a password-verified balance recharge dialog.
* **Incoming Transaction Scanner:** Periodically checks for new incoming transfers (`startTransactionScanner` + `Daf3aTxPrefs`), updates the balance automatically, and triggers an SMS notification.
* **Send Money (`TransferService` + `SendMoneyActivity`):**
  * **Daf3a Transfer:** Transfers funds between registered Daf3a accounts with recipient lookup, self-transfer prevention, balance validation, and 2FA confirmation.
  * **Wallet Transfer:** Simulated external mobile wallet transfer where the sender's balance is validated, deducted, and recorded in `TransactionEntity` (`receiverId = null`, `receiverPhone`) so it appears in both Transaction History and Spending Insights.
  * **Contact Picker:** Lets users select a recipient's phone number directly from device contacts (`ContactsContract`).
* **Shareable Transaction Receipts:** Renders transfer details inside a `MaterialCardView`, exports the card as a `Bitmap` via `Canvas`, and shares it through `FileProvider`.
* **Transaction History & Profile:** Lists Daf3a and external Wallet transfers from newest to oldest and displays account details (username, phone number, balance, and account ID).

### Agentic AI Assistant (Phase II)
* **Live Wallet Context (`AgentPromptBuilder`):** Fetches the signed-in user's username, phone, balance, and last 5 transactions from Room and injects them into the system prompt alongside structured `||ACTION=...||` rules.
* **Gemini API Client (`GeminiAgentClient`):** Communicates with Google's OpenAI-compatible Gemini endpoint (`gemini-3.5-flash-lite`) via **OkHttp3**, with the API key loaded securely from `local.properties` via `BuildConfig.GEMINI_API_KEY`.
* **Multi-Turn Chat UI & Voice Input (`AssistantActivity` + `AssistantScreen`):** Daf3a-themed Jetpack Compose chat interface with message bubbles, quick-suggestion chips, loading indicator, **Clear Chat**, persistent per-user conversation history (`ChatHistoryStorage` in `SharedPreferences`), and speech-to-text microphone input (`RecognizerIntent.ACTION_RECOGNIZE_SPEECH`).
* **Agentic App Control (`AgentActionParser` + `AgentActionExecutor`):** Strips `||ACTION=...||` tags from displayed replies and executes safe in-app actions:
  * **Navigate:** Opens Home, Send Money, Transaction History, or Profile.
  * **Pre-filled Send Money:** Opens `SendMoneyActivity` pre-filled with recipient (phone or resolved username), amount, and method (`Daf3a` or `Wallet`), **keeping 2FA/OTP verification intact**.
  * **Pre-filled Recharge:** Routes to `HomeActivity` and opens the Recharge dialog pre-filled with the requested amount, **keeping password verification intact**.
  * **Open Flutter Insights:** Launches the standalone Flutter companion app with live Room wallet data.

### Flutter Companion App — Daf3a Insights (Phase II)
* **Deep-Link & MethodChannel Bridge (`FlutterInsightsLauncher` + `IntentBridge`):** Android serializes the user's balance and transactions to JSON and launches `daf3a-flutter://insights` (`INSIGHTS_PAYLOAD`), received by Flutter over `MethodChannel('com.daf3a.insights/intent')` (supporting both cold start and `onNewIntent` updates, with a Demo Preview fallback when opened standalone).
* **Dashboard & Visualizations (`daf3a_insights/`):**
  * Custom Daf3a Material 3 theme (`Daf3aTheme`) matching `#1B4D3E`, `#2E8B57`, and `#F4F7F6`.
  * Summary cards for **Available Balance**, **Total Sent**, and **Total Received**.
  * **Spending by Recipient** interactive pie chart (`fl_chart` `PieChart`) with legend and empty state.
  * **Weekly Activity** 7-day grouped bar chart (`fl_chart` `BarChart`) comparing sent vs. received volume.
  * **Top Contacts** list (`ListView.separated`, `ListTile`, and `Fluttertoast` on tap).
  * **Back to Daf3a** navigation (`SystemNavigator.pop()`) to return seamlessly to the Android app.

### Automated Testing (Stretch)
* **50 Android JUnit + Mockito + Hamcrest unit tests:** `AuthServiceTest` (13), `TransferServiceTest` (10), `AgentActionParserTest` (17), `OtpManagerTest` (9), and `ExampleUnitTest` (1).
* **10 Flutter unit & widget tests:** `analytics_calculator_test.dart` (3) and `widget_test.dart` (7).

---

## Tech Stack

* **Android App:** Kotlin (`minSdk 24`, `compileSdk` / `targetSdk 37`, Java 11), Jetpack Compose + Material 3, XML (`TransactionReceiptActivity`), Room `v2.8.4` + KSP `v2.3.8`, Kotlin Coroutines, `SharedPreferences`, OkHttp3 `4.12.0`, JUnit 4 + Mockito-Kotlin `5.1.0` + Hamcrest `2.2`
* **Flutter Companion App:** Flutter (Dart `^3.5.0`, Material 3), `fl_chart`, `fluttertoast`, Android `MethodChannel` bridge

---

## Project Structure

```text
Mobile_Computing_Project/
├── app/src/main/java/com/example/mobile_computing_project/
│   ├── DataBase/
│   │   ├── DataBase.kt                 # Daf3aDatabase (Room v3), DAOs & entities
│   │   ├── UserEntity.kt / UserDao.kt
│   │   ├── TransactionEntity.kt / TransactionDao.kt
│   │   └── SessionManager.kt           # SharedPreferences wrapper (Daf3aPrefs & Daf3aTxPrefs)
│   ├── agent/
│   │   ├── AgentPromptBuilder.kt       # Live Room context + ||ACTION=...|| system prompt
│   │   ├── GeminiAgentClient.kt        # OkHttp3 client for Gemini API
│   │   ├── ChatHistoryStorage.kt       # Per-user SharedPreferences JSONArray history
│   │   ├── AgentActionParser.kt        # Parses & strips ||ACTION=...|| commands
│   │   ├── AgentActionExecutor.kt      # Executes Navigate, Send, Recharge, OpenFlutter
│   │   └── AssistantBridge.kt          # Adapters connecting UI, Gemini client, & storage
│   ├── services/
│   │   ├── AuthService.kt              # Injectable auth & registration business logic
│   │   └── TransferService.kt          # Injectable Daf3a/Wallet transfer & recharge logic
│   ├── ui/                             # Jetpack Compose screens (Login, Register, Assistant, Send, History, Profile, 2FA)
│   ├── utils/
│   │   ├── FlutterInsightsLauncher.kt  # Serializes Room data & launches daf3a-flutter://insights
│   │   ├── OtpManager.kt               # OTP generation and validation
│   │   └── SmsHelper.kt                # SMS notification helper
│   ├── MainActivity.kt                 # Login & Registration entry point
│   ├── HomeActivity.kt                 # Dashboard, balance recharge, & incoming scanner
│   ├── AssistantActivity.kt            # Agentic AI chat & voice activity
│   ├── SendMoneyActivity.kt            # Daf3a & Wallet transfers + pre-fill + contact picker
│   ├── TransactionReceiptActivity.kt   # Receipt card rendering & FileProvider sharing
│   ├── TransactionHistoryActivity.kt   # Chronological transaction log
│   └── ProfileActivity.kt              # User account details
├── app/src/test/.../                   # JUnit + Mockito tests (Auth, Transfer, Parser, OTP)
├── daf3a_insights/                     # Standalone Flutter companion app
│   ├── lib/
│   │   ├── main.dart
│   │   ├── theme/daf3a_theme.dart
│   │   ├── models/insights_data.dart
│   │   ├── services/intent_bridge.dart
│   │   ├── services/analytics_calculator.dart
│   │   ├── screens/insights_screen.dart
│   │   └── widgets/                    # spending_pie_chart, weekly_bar_chart, top_contacts_list
│   └── test/                           # Analytics unit tests & dashboard widget tests
└── Daf3a_ACM_Abstract.pdf              # ACM-formatted project summary paper
```

---

## Getting Started

### 1. Android App (`app/`)
1. Clone the repository:
   ```bash
   git clone https://github.com/JoeRagheb29/Mobile_Computing_Project.git
   ```
2. Add your Gemini API key to `local.properties` in the project root (gitignored):
   ```properties
   GEMINI_API_KEY=your_gemini_api_key_here
   ```
3. Open the project in **Android Studio**, let Gradle sync, and run the `app` configuration on an Android emulator or device (**Android 7.0 / API 24+**).
4. Run Android unit tests:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```

### 2. Flutter Companion App (`daf3a_insights/`)
1. Install the Flutter SDK and fetch dependencies:
   ```bash
   cd daf3a_insights
   flutter pub get
   ```
2. Install on the same Android device/emulator so **Spending Insights** and the AI Assistant can launch it via `daf3a-flutter://insights`:
   ```bash
   flutter run
   ```
3. Run Flutter tests:
   ```bash
   flutter test
   ```

---

## Team 30

* **Yousef Ayman Fathy** ([@YousefAyman92](https://github.com/YousefAyman92))
* **Yousef Ahmed Ebid** ([@Youssef-Ebid](https://github.com/Youssef-Ebid))
* **Hisham Mohamed Maher** ([@HishamMohamedMaher](https://github.com/HishamMohamedMaher))
* **Yousif Hassan Mamdouh** ([@usifhsan16](https://github.com/usifhsan16))
* **Youssef Ragheb Abdelbadie** ([@JoeRagheb29](https://github.com/JoeRagheb29))
* **Shahd Nagy Mohamed** ([@shahdnagy](https://github.com/shahdnagy))
