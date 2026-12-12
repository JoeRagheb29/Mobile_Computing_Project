import 'package:flutter_test/flutter_test.dart';

import 'package:daf3a_insights/main.dart';

void main() {
  testWidgets('Daf3a Insights home renders title', (WidgetTester tester) async {
    await tester.pumpWidget(const MyApp());

    expect(find.text('Daf3a Insights'), findsWidgets);
    expect(find.text('Ready to receive wallet data from Daf3a.'), findsOneWidget);
  });
}
