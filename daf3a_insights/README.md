# Daf3a Insights (Flutter Companion App)

Standalone Flutter analytics companion application for the **Daf3a Digital Wallet** Android project (Mobile Computing Course — Team 30).

## Features
- **Deep-Link & MethodChannel Bridge:** Launched from Daf3a's Home screen or AI Assistant via `daf3a-flutter://insights` with a JSON wallet payload (`INSIGHTS_PAYLOAD`) over `MethodChannel('com.daf3a.insights/intent')`, supporting live `onNewIntent` updates and a standalone Demo Preview fallback.
- **Daf3a Theme & Summary Cards:** Matches Daf3a's `#1B4D3E` / `#2E8B57` / `#F4F7F6` palette with **Available Balance**, **Total Sent**, and **Total Received** summary cards.
- **Data Visualizations (`fl_chart`):**
  - **Spending by Recipient:** Color-coded pie chart with interactive slice selection, percentages, legend, and empty state.
  - **Weekly Activity:** 7-day grouped bar chart comparing sent vs. received transfers.
- **Top Contacts (`ListView` + `Fluttertoast`):** Ranked list of frequent transfer partners with tap-to-toast details.
- **Back to Daf3a:** Smoothly returns to the Daf3a Android app using `SystemNavigator.pop()`.

## Commands
```bash
flutter pub get
flutter analyze
flutter test
flutter run
```
