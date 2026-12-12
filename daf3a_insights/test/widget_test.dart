import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';

import 'package:daf3a_insights/main.dart';
import 'package:daf3a_insights/services/analytics_calculator.dart';
import 'package:daf3a_insights/widgets/spending_pie_chart.dart';
import 'package:daf3a_insights/widgets/top_contacts_list.dart';
import 'package:daf3a_insights/widgets/weekly_bar_chart.dart';

void main() {
  testWidgets(
      'Daf3a Insights dashboard renders header, cards, charts, and contacts',
      (WidgetTester tester) async {
    await tester.pumpWidget(const MyApp());

    expect(find.text('Daf3a Insights'), findsOneWidget);
    expect(find.text('Welcome, Demo User'), findsOneWidget);
    expect(find.text('Available Balance'), findsOneWidget);
    expect(find.text('Total Sent'), findsOneWidget);
    expect(find.text('Total Received'), findsOneWidget);
    expect(find.text('EGP 3,450'), findsOneWidget);
    expect(find.text('EGP 1,000'), findsOneWidget);
    expect(find.text('EGP 800'), findsWidgets);

    expect(find.text('Spending by Recipient'), findsOneWidget);
    expect(find.text('Weekly Activity'), findsOneWidget);
    expect(find.text('Top Contacts'), findsOneWidget);
    expect(find.text('Shahd'), findsOneWidget);
    expect(find.text('Ahmed'), findsWidgets);
    expect(find.text('Hisham'), findsWidgets);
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
