import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';

import 'package:daf3a_insights/main.dart';
import 'package:daf3a_insights/screens/insights_screen.dart';
import 'package:daf3a_insights/services/analytics_calculator.dart';
import 'package:daf3a_insights/services/intent_bridge.dart';
import 'package:daf3a_insights/widgets/spending_pie_chart.dart';
import 'package:daf3a_insights/widgets/top_contacts_list.dart';
import 'package:daf3a_insights/widgets/weekly_bar_chart.dart';

void main() {
  testWidgets(
      'Daf3a Insights dashboard loads sample payload and renders Back to Daf3a',
      (WidgetTester tester) async {
    const MethodChannel channel = MethodChannel('com.daf3a.insights/intent');
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, (MethodCall call) async => null);
    addTearDown(() {
      TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
          .setMockMethodCallHandler(channel, null);
    });

    await tester.pumpWidget(const MyApp());
    await tester.pumpAndSettle();

    expect(find.text('Daf3a Insights'), findsOneWidget);
    expect(find.text('Welcome, Demo User'), findsOneWidget);
    expect(find.text('Demo Preview'), findsOneWidget);
    expect(find.text('Available Balance'), findsOneWidget);
    expect(find.text('Total Sent'), findsOneWidget);
    expect(find.text('Total Received'), findsOneWidget);
    expect(find.text('EGP 3,450'), findsOneWidget);
    expect(find.text('EGP 1,000'), findsOneWidget);
    expect(find.text('EGP 800'), findsWidgets);

    expect(find.text('Spending by Recipient'), findsOneWidget);
    expect(find.text('Weekly Activity'), findsOneWidget);
    expect(find.text('Top Contacts'), findsOneWidget);
    expect(find.text('Back to Daf3a'), findsOneWidget);
  });

  testWidgets('InsightsScreen renders live Daf3a intent payload',
      (WidgetTester tester) async {
    const String liveJson = '''
    {
      "userId": 7,
      "username": "Yousef",
      "balance": 5200,
      "transactions": [
        { "id": 1, "counterparty": "Ahmed", "amount": 400, "type": "SENT", "timestamp": 1797100000000 },
        { "id": 2, "counterparty": "Shahd", "amount": 900, "type": "RECEIVED", "timestamp": 1797100000000 }
      ]
    }
    ''';

    await tester.pumpWidget(
      MaterialApp(
        home: InsightsScreen(
          payloadLoader: () async => const IntentPayloadResult(
            rawJson: liveJson,
            isLiveData: true,
          ),
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('Welcome, Yousef'), findsOneWidget);
    expect(find.text('Account ID: #7'), findsOneWidget);
    expect(find.text('Live Daf3a Data'), findsOneWidget);
    expect(find.text('EGP 5,200'), findsOneWidget);
    expect(find.text('EGP 400'), findsWidgets);
    expect(find.text('EGP 900'), findsWidgets);
  });

  testWidgets('InsightsScreen handles empty transactions cleanly',
      (WidgetTester tester) async {
    const String emptyJson = '''
    {
      "userId": 3,
      "username": "New User",
      "balance": 1000,
      "transactions": []
    }
    ''';

    await tester.pumpWidget(
      MaterialApp(
        home: InsightsScreen(
          payloadLoader: () async => const IntentPayloadResult(
            rawJson: emptyJson,
            isLiveData: true,
          ),
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('Welcome, New User'), findsOneWidget);
    expect(find.text('No outgoing transfers yet'), findsOneWidget);
    expect(find.text('No activity in the last 7 days'), findsOneWidget);
    expect(find.text('No contacts yet'), findsOneWidget);
  });

  testWidgets('InsightsScreen shows error state and Retry on invalid payload',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      MaterialApp(
        home: InsightsScreen(
          payloadLoader: () async => const IntentPayloadResult(
            rawJson: '{invalid-json',
            isLiveData: true,
          ),
        ),
      ),
    );
    await tester.pumpAndSettle();

    expect(find.text('Unable to Load Insights'), findsOneWidget);
    expect(find.text('Retry'), findsOneWidget);
    expect(find.text('Back to Daf3a'), findsOneWidget);
  });

  testWidgets('SpendingPieChart shows empty state when no outgoing transfers',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      const MaterialApp(
        home: Scaffold(
          body: SpendingPieChart(recipients: <RecipientStat>[]),
        ),
      ),
    );

    expect(find.text('Spending by Recipient'), findsOneWidget);
    expect(find.text('No outgoing transfers yet'), findsOneWidget);
  });

  testWidgets('WeeklyBarChart shows empty state when all days have zero volume',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      const MaterialApp(
        home: Scaffold(
          body: WeeklyBarChart(weeklyActivity: <DailyActivity>[]),
        ),
      ),
    );

    expect(find.text('Weekly Activity'), findsOneWidget);
    expect(find.text('No activity in the last 7 days'), findsOneWidget);
  });

  testWidgets('TopContactsList shows empty state when contacts list is empty',
      (WidgetTester tester) async {
    await tester.pumpWidget(
      const MaterialApp(
        home: Scaffold(
          body: TopContactsList(contacts: <RecipientStat>[]),
        ),
      ),
    );

    expect(find.text('Top Contacts'), findsOneWidget);
    expect(find.text('No contacts yet'), findsOneWidget);
  });
}
