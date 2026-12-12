import 'package:flutter_test/flutter_test.dart';
import 'package:daf3a_insights/models/insights_data.dart';
import 'package:daf3a_insights/services/analytics_calculator.dart';

void main() {
  test('InsightsPayload parses shared JSON contract', () {
    const String raw = '''
    {
      "userId": 7,
      "username": "Yousef",
      "balance": 2500,
      "transactions": [
        { "id": 1, "counterparty": "Ahmed", "amount": 200, "type": "SENT", "timestamp": 1733990400000 },
        { "id": 2, "counterparty": "Shahd", "amount": 500, "type": "RECEIVED", "timestamp": 1733990400000 }
      ]
    }
    ''';

    final InsightsPayload payload = InsightsPayload.fromRawJson(raw);

    expect(payload.userId, 7);
    expect(payload.username, 'Yousef');
    expect(payload.balance, 2500.0);
    expect(payload.transactions.length, 2);
    expect(payload.transactions[0].type, TransactionType.sent);
    expect(payload.transactions[1].type, TransactionType.received);
  });

  test('AnalyticsCalculator aggregates totals, recipients, and weekly buckets', () {
    final DateTime fixedNow = DateTime(2026, 12, 12, 14, 0);
    final List<TransactionItem> items = <TransactionItem>[
      TransactionItem(
        id: 1,
        counterparty: 'Ahmed',
        amount: 300,
        type: TransactionType.sent,
        timestamp: fixedNow.millisecondsSinceEpoch,
      ),
      TransactionItem(
        id: 2,
        counterparty: 'Ahmed',
        amount: 100,
        type: TransactionType.sent,
        timestamp: fixedNow.subtract(const Duration(days: 1)).millisecondsSinceEpoch,
      ),
      TransactionItem(
        id: 3,
        counterparty: 'Hisham',
        amount: 100,
        type: TransactionType.sent,
        timestamp: fixedNow.subtract(const Duration(days: 2)).millisecondsSinceEpoch,
      ),
      TransactionItem(
        id: 4,
        counterparty: 'Shahd',
        amount: 700,
        type: TransactionType.received,
        timestamp: fixedNow.millisecondsSinceEpoch,
      ),
    ];

    final AnalyticsSummary summary =
        AnalyticsCalculator.summarize(items, now: fixedNow);

    expect(summary.totalSent, 500.0);
    expect(summary.totalReceived, 700.0);
    expect(summary.netFlow, 200.0);

    expect(summary.spendingByRecipient.length, 2);
    expect(summary.spendingByRecipient.first.name, 'Ahmed');
    expect(summary.spendingByRecipient.first.totalAmount, 400.0);
    expect(summary.spendingByRecipient.first.percentage, 80.0);

    expect(summary.weeklyActivity.length, 7);
    expect(summary.weeklyActivity.last.sentAmount, 300.0);
    expect(summary.weeklyActivity.last.receivedAmount, 700.0);

    expect(summary.topContacts.first.name, 'Shahd');
  });

  test('AnalyticsCalculator handles empty transactions safely', () {
    final AnalyticsSummary summary =
        AnalyticsCalculator.summarize(const <TransactionItem>[]);

    expect(summary.totalSent, 0.0);
    expect(summary.totalReceived, 0.0);
    expect(summary.spendingByRecipient, isEmpty);
    expect(summary.topContacts, isEmpty);
    expect(summary.weeklyActivity.length, 7);
  });
}
