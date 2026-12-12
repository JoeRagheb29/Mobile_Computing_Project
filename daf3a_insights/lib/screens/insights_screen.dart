import 'package:flutter/material.dart';
import '../services/analytics_calculator.dart';
import '../theme/daf3a_theme.dart';
import '../widgets/spending_pie_chart.dart';
import '../widgets/top_contacts_list.dart';
import '../widgets/weekly_bar_chart.dart';

class InsightsScreen extends StatefulWidget {
  const InsightsScreen({super.key});

  @override
  State<InsightsScreen> createState() => _InsightsScreenState();
}

class _InsightsScreenState extends State<InsightsScreen> {
  // Mock wallet preview data (wired to IntentBridge & AnalyticsCalculator in Commit 4)
  final String _username = 'Demo User';
  final int _userId = 1;
  final double _availableBalance = 3450.0;
  final double _totalSent = 1000.0;
  final double _totalReceived = 800.0;
  final List<RecipientStat> _spendingByRecipient = const <RecipientStat>[
    RecipientStat(
      name: 'Ahmed',
      totalAmount: 700.0,
      transactionCount: 2,
      percentage: 70.0,
    ),
    RecipientStat(
      name: 'Hisham',
      totalAmount: 300.0,
      transactionCount: 1,
      percentage: 30.0,
    ),
  ];

  final List<DailyActivity> _weeklyActivity = <DailyActivity>[
    DailyActivity(
      label: 'Sun',
      date: DateTime(2026, 12, 6),
      sentAmount: 0.0,
      receivedAmount: 0.0,
    ),
    DailyActivity(
      label: 'Mon',
      date: DateTime(2026, 12, 7),
      sentAmount: 250.0,
      receivedAmount: 0.0,
    ),
    DailyActivity(
      label: 'Tue',
      date: DateTime(2026, 12, 8),
      sentAmount: 0.0,
      receivedAmount: 0.0,
    ),
    DailyActivity(
      label: 'Wed',
      date: DateTime(2026, 12, 9),
      sentAmount: 300.0,
      receivedAmount: 0.0,
    ),
    DailyActivity(
      label: 'Thu',
      date: DateTime(2026, 12, 10),
      sentAmount: 0.0,
      receivedAmount: 800.0,
    ),
    DailyActivity(
      label: 'Fri',
      date: DateTime(2026, 12, 11),
      sentAmount: 450.0,
      receivedAmount: 0.0,
    ),
    DailyActivity(
      label: 'Sat',
      date: DateTime(2026, 12, 12),
      sentAmount: 0.0,
      receivedAmount: 0.0,
    ),
  ];

  final List<RecipientStat> _topContacts = const <RecipientStat>[
    RecipientStat(
      name: 'Shahd',
      totalAmount: 800.0,
      transactionCount: 1,
      percentage: 44.4,
    ),
    RecipientStat(
      name: 'Ahmed',
      totalAmount: 700.0,
      transactionCount: 2,
      percentage: 38.9,
    ),
    RecipientStat(
      name: 'Hisham',
      totalAmount: 300.0,
      transactionCount: 1,
      percentage: 16.7,
    ),
  ];

  String _formatEgp(double amount) {
    final bool isWhole = amount == amount.truncateToDouble();
    final String raw =
        isWhole ? amount.toInt().toString() : amount.toStringAsFixed(2);
    final List<String> parts = raw.split('.');
    final String integerPart = parts[0];
    final bool isNegative = integerPart.startsWith('-');
    final String digits = isNegative ? integerPart.substring(1) : integerPart;

    final StringBuffer buffer = StringBuffer();
    for (int i = 0; i < digits.length; i++) {
      final int remaining = digits.length - i;
      if (i > 0 && remaining % 3 == 0) {
        buffer.write(',');
      }
      buffer.write(digits[i]);
    }

    final String sign = isNegative ? '-' : '';
    final String decimals = parts.length > 1 ? '.${parts[1]}' : '';
    return 'EGP $sign$buffer$decimals';
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text(
          'Daf3a Insights',
          style: TextStyle(fontWeight: FontWeight.bold),
        ),
      ),
      body: SingleChildScrollView(
        padding: const EdgeInsets.all(16.0),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: <Widget>[
            // Header section matching Daf3a HomeScreen
            Text(
              'Welcome, $_username',
              style: const TextStyle(
                fontSize: 26.0,
                fontWeight: FontWeight.bold,
                color: Daf3aTheme.primary,
              ),
            ),
            const SizedBox(height: 4.0),
            Text(
              'Account ID: #$_userId • Spending Overview',
              style: const TextStyle(
                fontSize: 14.0,
                color: Daf3aTheme.textMuted,
              ),
            ),
            const SizedBox(height: 20.0),

            // Highlighted Available Balance card
            _BalanceCard(
              formattedBalance: _formatEgp(_availableBalance),
            ),
            const SizedBox(height: 16.0),

            // Total Sent & Total Received summary cards
            Row(
              children: <Widget>[
                Expanded(
                  child: _SummaryCard(
                    title: 'Total Sent',
                    formattedAmount: _formatEgp(_totalSent),
                    icon: Icons.arrow_upward_rounded,
                    accentColor: Daf3aTheme.sentColor,
                    iconBackgroundColor: Daf3aTheme.sentSurface,
                  ),
                ),
                const SizedBox(width: 12.0),
                Expanded(
                  child: _SummaryCard(
                    title: 'Total Received',
                    formattedAmount: _formatEgp(_totalReceived),
                    icon: Icons.arrow_downward_rounded,
                    accentColor: Daf3aTheme.receivedColor,
                    iconBackgroundColor: Daf3aTheme.receivedSurface,
                  ),
                ),
              ],
            ),
            const SizedBox(height: 20.0),

            // Spending breakdown pie chart by recipient
            SpendingPieChart(recipients: _spendingByRecipient),
            const SizedBox(height: 16.0),

            // Weekly sent vs. received activity bar chart
            WeeklyBarChart(weeklyActivity: _weeklyActivity),
            const SizedBox(height: 16.0),

            // Most frequent transfer contacts list
            TopContactsList(contacts: _topContacts),
            const SizedBox(height: 16.0),
          ],
        ),
      ),
    );
  }
}

class _BalanceCard extends StatelessWidget {
  final String formattedBalance;

  const _BalanceCard({required this.formattedBalance});

  @override
  Widget build(BuildContext context) {
    return Card(
      color: Daf3aTheme.primary,
      elevation: 4.0,
      child: Padding(
        padding: const EdgeInsets.all(20.0),
        child: Row(
          children: <Widget>[
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: <Widget>[
                  const Text(
                    'Available Balance',
                    style: TextStyle(
                      fontSize: 14.0,
                      color: Colors.white70,
                    ),
                  ),
                  const SizedBox(height: 8.0),
                  FittedBox(
                    fit: BoxFit.scaleDown,
                    alignment: Alignment.centerLeft,
                    child: Text(
                      formattedBalance,
                      style: const TextStyle(
                        fontSize: 30.0,
                        fontWeight: FontWeight.w800,
                        color: Colors.white,
                      ),
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(width: 12.0),
            Container(
              padding: const EdgeInsets.all(12.0),
              decoration: BoxDecoration(
                color: const Color(0x26FFFFFF),
                borderRadius: BorderRadius.circular(12.0),
              ),
              child: const Icon(
                Icons.account_balance_wallet_outlined,
                color: Colors.white,
                size: 28.0,
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _SummaryCard extends StatelessWidget {
  final String title;
  final String formattedAmount;
  final IconData icon;
  final Color accentColor;
  final Color iconBackgroundColor;

  const _SummaryCard({
    required this.title,
    required this.formattedAmount,
    required this.icon,
    required this.accentColor,
    required this.iconBackgroundColor,
  });

  @override
  Widget build(BuildContext context) {
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16.0),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: <Widget>[
            Container(
              padding: const EdgeInsets.all(8.0),
              decoration: BoxDecoration(
                color: iconBackgroundColor,
                borderRadius: BorderRadius.circular(10.0),
              ),
              child: Icon(
                icon,
                color: accentColor,
                size: 20.0,
              ),
            ),
            const SizedBox(height: 12.0),
            Text(
              title,
              style: const TextStyle(
                fontSize: 13.0,
                fontWeight: FontWeight.w500,
                color: Daf3aTheme.textMuted,
              ),
            ),
            const SizedBox(height: 4.0),
            FittedBox(
              fit: BoxFit.scaleDown,
              alignment: Alignment.centerLeft,
              child: Text(
                formattedAmount,
                style: TextStyle(
                  fontSize: 18.0,
                  fontWeight: FontWeight.bold,
                  color: accentColor,
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
