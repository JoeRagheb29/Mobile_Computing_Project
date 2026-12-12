import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import '../models/insights_data.dart';
import '../services/analytics_calculator.dart';
import '../services/intent_bridge.dart';
import '../theme/daf3a_theme.dart';
import '../widgets/spending_pie_chart.dart';
import '../widgets/top_contacts_list.dart';
import '../widgets/weekly_bar_chart.dart';

class InsightsScreen extends StatefulWidget {
  final Future<IntentPayloadResult> Function()? payloadLoader;

  const InsightsScreen({
    super.key,
    this.payloadLoader,
  });

  @override
  State<InsightsScreen> createState() => _InsightsScreenState();
}

class _InsightsScreenState extends State<InsightsScreen> {
  bool _isLoading = true;
  String? _errorMessage;
  bool _isLiveData = false;
  InsightsPayload? _payload;
  AnalyticsSummary? _summary;

  @override
  void initState() {
    super.initState();
    _loadInitialData();
    IntentBridge.listenForUpdates((String rawJson) {
      _applyRawJson(rawJson, isLiveData: true);
    });
  }

  Future<void> _loadInitialData() async {
    if (!_isLoading || _errorMessage != null) {
      setState(() {
        _isLoading = true;
        _errorMessage = null;
      });
    }

    try {
      final Future<IntentPayloadResult> Function() loader =
          widget.payloadLoader ?? IntentBridge.getInitialPayload;
      final IntentPayloadResult result = await loader();
      _applyRawJson(result.rawJson, isLiveData: result.isLiveData);
    } catch (_) {
      if (!mounted) {
        return;
      }
      setState(() {
        _isLoading = false;
        _errorMessage =
            'Could not load your Daf3a insights data. Please try again.';
      });
    }
  }

  void _applyRawJson(String rawJson, {required bool isLiveData}) {
    try {
      final InsightsPayload payload = InsightsPayload.fromRawJson(rawJson);
      final AnalyticsSummary summary =
          AnalyticsCalculator.summarize(payload.transactions);

      if (!mounted) {
        return;
      }
      setState(() {
        _payload = payload;
        _summary = summary;
        _isLiveData = isLiveData;
        _isLoading = false;
        _errorMessage = null;
      });
    } catch (_) {
      if (!mounted) {
        return;
      }
      setState(() {
        _isLoading = false;
        _errorMessage = 'Received invalid wallet data from Daf3a.';
      });
    }
  }

  void _returnToDaf3a() {
    SystemNavigator.pop();
  }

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
        leading: IconButton(
          icon: const Icon(Icons.arrow_back),
          tooltip: 'Back to Daf3a',
          onPressed: _returnToDaf3a,
        ),
        title: const Text(
          'Daf3a Insights',
          style: TextStyle(fontWeight: FontWeight.bold),
        ),
      ),
      body: _buildBody(),
    );
  }

  Widget _buildBody() {
    if (_isLoading) {
      return const Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: <Widget>[
            CircularProgressIndicator(color: Daf3aTheme.primary),
            SizedBox(height: 16.0),
            Text(
              'Loading your Daf3a insights...',
              style: TextStyle(
                fontSize: 15.0,
                color: Daf3aTheme.textMuted,
              ),
            ),
          ],
        ),
      );
    }

    if (_errorMessage != null || _payload == null || _summary == null) {
      return Center(
        child: Padding(
          padding: const EdgeInsets.all(24.0),
          child: Card(
            child: Padding(
              padding: const EdgeInsets.all(24.0),
              child: Column(
                mainAxisSize: MainAxisSize.min,
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: <Widget>[
                  const Icon(
                    Icons.error_outline_rounded,
                    size: 48.0,
                    color: Daf3aTheme.sentColor,
                  ),
                  const SizedBox(height: 12.0),
                  const Text(
                    'Unable to Load Insights',
                    textAlign: TextAlign.center,
                    style: TextStyle(
                      fontSize: 18.0,
                      fontWeight: FontWeight.bold,
                      color: Daf3aTheme.textPrimary,
                    ),
                  ),
                  const SizedBox(height: 8.0),
                  Text(
                    _errorMessage ?? 'Something went wrong.',
                    textAlign: TextAlign.center,
                    style: const TextStyle(
                      fontSize: 14.0,
                      color: Daf3aTheme.textMuted,
                    ),
                  ),
                  const SizedBox(height: 20.0),
                  SizedBox(
                    height: 48.0,
                    child: ElevatedButton(
                      onPressed: _loadInitialData,
                      child: const Text('Retry'),
                    ),
                  ),
                  const SizedBox(height: 12.0),
                  SizedBox(
                    height: 48.0,
                    child: OutlinedButton.icon(
                      onPressed: _returnToDaf3a,
                      icon: const Icon(
                        Icons.arrow_back_rounded,
                        color: Daf3aTheme.primary,
                      ),
                      label: const Text(
                        'Back to Daf3a',
                        style: TextStyle(
                          fontWeight: FontWeight.bold,
                          color: Daf3aTheme.primary,
                        ),
                      ),
                    ),
                  ),
                ],
              ),
            ),
          ),
        ),
      );
    }

    final InsightsPayload payload = _payload!;
    final AnalyticsSummary summary = _summary!;

    return SingleChildScrollView(
      padding: const EdgeInsets.all(16.0),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: <Widget>[
          // Header section matching Daf3a HomeScreen
          Text(
            'Welcome, ${payload.username}',
            style: const TextStyle(
              fontSize: 26.0,
              fontWeight: FontWeight.bold,
              color: Daf3aTheme.primary,
            ),
          ),
          const SizedBox(height: 6.0),
          Row(
            children: <Widget>[
              Text(
                'Account ID: #${payload.userId}',
                style: const TextStyle(
                  fontSize: 14.0,
                  color: Daf3aTheme.textMuted,
                ),
              ),
              const SizedBox(width: 10.0),
              _DataSourceBadge(isLiveData: _isLiveData),
            ],
          ),
          const SizedBox(height: 20.0),

          // Highlighted Available Balance card
          _BalanceCard(
            formattedBalance: _formatEgp(payload.balance),
          ),
          const SizedBox(height: 16.0),

          // Total Sent & Total Received summary cards
          Row(
            children: <Widget>[
              Expanded(
                child: _SummaryCard(
                  title: 'Total Sent',
                  formattedAmount: _formatEgp(summary.totalSent),
                  icon: Icons.arrow_upward_rounded,
                  accentColor: Daf3aTheme.sentColor,
                  iconBackgroundColor: Daf3aTheme.sentSurface,
                ),
              ),
              const SizedBox(width: 12.0),
              Expanded(
                child: _SummaryCard(
                  title: 'Total Received',
                  formattedAmount: _formatEgp(summary.totalReceived),
                  icon: Icons.arrow_downward_rounded,
                  accentColor: Daf3aTheme.receivedColor,
                  iconBackgroundColor: Daf3aTheme.receivedSurface,
                ),
              ),
            ],
          ),

          if (payload.transactions.isEmpty) ...<Widget>[
            const SizedBox(height: 16.0),
            const _EmptyTransactionsBanner(),
          ],

          const SizedBox(height: 20.0),

          // Spending breakdown pie chart by recipient
          SpendingPieChart(recipients: summary.spendingByRecipient),
          const SizedBox(height: 16.0),

          // Weekly sent vs. received activity bar chart
          WeeklyBarChart(weeklyActivity: summary.weeklyActivity),
          const SizedBox(height: 16.0),

          // Most frequent transfer contacts list
          TopContactsList(contacts: summary.topContacts),
          const SizedBox(height: 24.0),

          // Back to Daf3a button matching Daf3a Android button styling
          SizedBox(
            height: 50.0,
            child: ElevatedButton.icon(
              onPressed: _returnToDaf3a,
              icon: const Icon(Icons.arrow_back_rounded),
              label: const Text('Back to Daf3a'),
            ),
          ),
          const SizedBox(height: 16.0),
        ],
      ),
    );
  }
}

class _DataSourceBadge extends StatelessWidget {
  final bool isLiveData;

  const _DataSourceBadge({required this.isLiveData});

  @override
  Widget build(BuildContext context) {
    final Color backgroundColor =
        isLiveData ? Daf3aTheme.receivedSurface : const Color(0xFFE5E7EB);
    final Color textColor =
        isLiveData ? Daf3aTheme.receivedColor : Daf3aTheme.textMuted;

    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10.0, vertical: 4.0),
      decoration: BoxDecoration(
        color: backgroundColor,
        borderRadius: BorderRadius.circular(20.0),
      ),
      child: Text(
        isLiveData ? 'Live Daf3a Data' : 'Demo Preview',
        style: TextStyle(
          fontSize: 11.0,
          fontWeight: FontWeight.w600,
          color: textColor,
        ),
      ),
    );
  }
}

class _EmptyTransactionsBanner extends StatelessWidget {
  const _EmptyTransactionsBanner();

  @override
  Widget build(BuildContext context) {
    return const Card(
      child: Padding(
        padding: EdgeInsets.all(16.0),
        child: Row(
          children: <Widget>[
            Icon(
              Icons.info_outline_rounded,
              color: Daf3aTheme.primary,
            ),
            SizedBox(width: 12.0),
            Expanded(
              child: Text(
                'No transactions yet. Transfers you make in Daf3a will automatically appear here.',
                style: TextStyle(
                  fontSize: 13.0,
                  color: Daf3aTheme.textMuted,
                ),
              ),
            ),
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
