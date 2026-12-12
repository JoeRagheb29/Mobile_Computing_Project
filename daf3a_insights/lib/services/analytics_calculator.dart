import '../models/insights_data.dart';

class RecipientStat {
  final String name;
  final double totalAmount;
  final int transactionCount;
  final double percentage;

  const RecipientStat({
    required this.name,
    required this.totalAmount,
    required this.transactionCount,
    required this.percentage,
  });
}

class DailyActivity {
  final String label;
  final DateTime date;
  final double sentAmount;
  final double receivedAmount;

  const DailyActivity({
    required this.label,
    required this.date,
    required this.sentAmount,
    required this.receivedAmount,
  });
}

class AnalyticsSummary {
  final double totalSent;
  final double totalReceived;
  final double netFlow;
  final List<RecipientStat> spendingByRecipient;
  final List<DailyActivity> weeklyActivity;
  final List<RecipientStat> topContacts;

  const AnalyticsSummary({
    required this.totalSent,
    required this.totalReceived,
    required this.netFlow,
    required this.spendingByRecipient,
    required this.weeklyActivity,
    required this.topContacts,
  });
}

class AnalyticsCalculator {
  static const List<String> _weekdayLabels = <String>[
    'Mon',
    'Tue',
    'Wed',
    'Thu',
    'Fri',
    'Sat',
    'Sun',
  ];

  static AnalyticsSummary summarize(
    List<TransactionItem> transactions, {
    DateTime? now,
  }) {
    final DateTime reference = now ?? DateTime.now();
    final DateTime today =
        DateTime(reference.year, reference.month, reference.day);

    double totalSent = 0.0;
    double totalReceived = 0.0;

    final Map<String, double> sentByName = <String, double>{};
    final Map<String, int> sentCountByName = <String, int>{};

    final Map<String, double> allVolumeByName = <String, double>{};
    final Map<String, int> allCountByName = <String, int>{};

    final Map<DateTime, double> dailySent = <DateTime, double>{};
    final Map<DateTime, double> dailyReceived = <DateTime, double>{};

    for (final TransactionItem tx in transactions) {
      final DateTime txDay =
          DateTime(tx.dateTime.year, tx.dateTime.month, tx.dateTime.day);

      allVolumeByName[tx.counterparty] =
          (allVolumeByName[tx.counterparty] ?? 0.0) + tx.amount;
      allCountByName[tx.counterparty] =
          (allCountByName[tx.counterparty] ?? 0) + 1;

      if (tx.type == TransactionType.sent) {
        totalSent += tx.amount;
        sentByName[tx.counterparty] =
            (sentByName[tx.counterparty] ?? 0.0) + tx.amount;
        sentCountByName[tx.counterparty] =
            (sentCountByName[tx.counterparty] ?? 0) + 1;
        dailySent[txDay] = (dailySent[txDay] ?? 0.0) + tx.amount;
      } else {
        totalReceived += tx.amount;
        dailyReceived[txDay] = (dailyReceived[txDay] ?? 0.0) + tx.amount;
      }
    }

    final List<RecipientStat> spendingByRecipient = sentByName.entries
        .map(
          (MapEntry<String, double> entry) => RecipientStat(
            name: entry.key,
            totalAmount: entry.value,
            transactionCount: sentCountByName[entry.key] ?? 0,
            percentage:
                totalSent > 0 ? (entry.value / totalSent) * 100.0 : 0.0,
          ),
        )
        .toList()
      ..sort(
        (RecipientStat a, RecipientStat b) =>
            b.totalAmount.compareTo(a.totalAmount),
      );

    final double totalVolume = totalSent + totalReceived;
    final List<RecipientStat> topContacts = (allVolumeByName.entries
            .map(
              (MapEntry<String, double> entry) => RecipientStat(
                name: entry.key,
                totalAmount: entry.value,
                transactionCount: allCountByName[entry.key] ?? 0,
                percentage: totalVolume > 0
                    ? (entry.value / totalVolume) * 100.0
                    : 0.0,
              ),
            )
            .toList()
          ..sort(
            (RecipientStat a, RecipientStat b) =>
                b.totalAmount.compareTo(a.totalAmount),
          ))
        .take(5)
        .toList();

    final List<DailyActivity> weeklyActivity = List<DailyActivity>.generate(
      7,
      (int index) {
        final DateTime day = today.subtract(Duration(days: 6 - index));
        return DailyActivity(
          label: _weekdayLabels[day.weekday - 1],
          date: day,
          sentAmount: dailySent[day] ?? 0.0,
          receivedAmount: dailyReceived[day] ?? 0.0,
        );
      },
    );

    return AnalyticsSummary(
      totalSent: totalSent,
      totalReceived: totalReceived,
      netFlow: totalReceived - totalSent,
      spendingByRecipient: spendingByRecipient,
      weeklyActivity: weeklyActivity,
      topContacts: topContacts,
    );
  }
}
