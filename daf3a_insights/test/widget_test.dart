import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';

import 'package:daf3a_insights/main.dart';
import 'package:daf3a_insights/services/analytics_calculator.dart';
import 'package:daf3a_insights/widgets/spending_pie_chart.dart';

void main() {
  testWidgets('Daf3a Insights dashboard renders header, cards, and pie chart',
      (WidgetTester tester) async {
    await tester.pumpWidget(const MyApp());

    expect(find.text('Daf3a Insights'), findsOneWidget);
    expect(find.text('Welcome, Demo User'), findsOneWidget);
    expect(find.text('Available Balance'), findsOneWidget);
    expect(find.text('Total Sent'), findsOneWidget);
    expect(find.text('Total Received'), findsOneWidget);
    expect(find.text('EGP 3,450'), findsOneWidget);
    expect(find.text('EGP 1,000'), findsOneWidget);
    expect(find.text('EGP 800'), findsOneWidget);

    expect(find.text('Spending by Recipient'), findsOneWidget);
    expect(find.text('Ahmed'), findsOneWidget);
    expect(find.text('Hisham'), findsOneWidget);
    expect(find.text('70.0%'), findsOneWidget);
    expect(find.text('30.0%'), findsOneWidget);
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
}
