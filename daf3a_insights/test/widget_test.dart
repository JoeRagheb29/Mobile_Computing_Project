import 'package:flutter_test/flutter_test.dart';

import 'package:daf3a_insights/main.dart';

void main() {
  testWidgets('Daf3a Insights dashboard renders header and summary cards',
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
  });
}
