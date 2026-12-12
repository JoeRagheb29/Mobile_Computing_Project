import 'package:fl_chart/fl_chart.dart';
import 'package:flutter/material.dart';
import '../services/analytics_calculator.dart';
import '../theme/daf3a_theme.dart';

class SpendingPieChart extends StatefulWidget {
  final List<RecipientStat> recipients;

  const SpendingPieChart({
    super.key,
    required this.recipients,
  });

  @override
  State<SpendingPieChart> createState() => _SpendingPieChartState();
}

class _SpendingPieChartState extends State<SpendingPieChart> {
  static const List<Color> _sliceColors = <Color>[
    Daf3aTheme.primary, // Deep Fintech Green
    Daf3aTheme.secondary, // Emerald Accent
    Color(0xFF4CAF7D), // Mint Green
    Color(0xFFE69F00), // Warm Amber
    Color(0xFF3B82F6), // Slate Blue
    Color(0xFFD97706), // Ochre
  ];

  int _touchedIndex = -1;

  Color _colorForIndex(int index) {
    return _sliceColors[index % _sliceColors.length];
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
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(20.0),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: <Widget>[
            const Text(
              'Spending by Recipient',
              style: TextStyle(
                fontSize: 18.0,
                fontWeight: FontWeight.bold,
                color: Daf3aTheme.primary,
              ),
            ),
            const SizedBox(height: 4.0),
            const Text(
              'Breakdown of your outgoing Daf3a transfers',
              style: TextStyle(
                fontSize: 13.0,
                color: Daf3aTheme.textMuted,
              ),
            ),
            const SizedBox(height: 20.0),
            if (widget.recipients.isEmpty)
              const _EmptySpendingState()
            else
              Column(
                children: <Widget>[
                  SizedBox(
                    height: 210.0,
                    child: PieChart(
                      PieChartData(
                        sectionsSpace: 2.0,
                        centerSpaceRadius: 42.0,
                        pieTouchData: PieTouchData(
                          touchCallback: (
                            FlTouchEvent event,
                            PieTouchResponse? response,
                          ) {
                            setState(() {
                              if (!event.isInterestedForInteractions ||
                                  response == null ||
                                  response.touchedSection == null) {
                                _touchedIndex = -1;
                                return;
                              }
                              _touchedIndex = response
                                  .touchedSection!.touchedSectionIndex;
                            });
                          },
                        ),
                        sections: List<PieChartSectionData>.generate(
                          widget.recipients.length,
                          (int index) {
                            final RecipientStat stat =
                                widget.recipients[index];
                            final bool isTouched = index == _touchedIndex;
                            return PieChartSectionData(
                              color: _colorForIndex(index),
                              value: stat.totalAmount,
                              title: '${stat.percentage.toStringAsFixed(0)}%',
                              radius: isTouched ? 64.0 : 56.0,
                              titleStyle: const TextStyle(
                                fontSize: 13.0,
                                fontWeight: FontWeight.bold,
                                color: Colors.white,
                              ),
                            );
                          },
                        ),
                      ),
                    ),
                  ),
                  const SizedBox(height: 20.0),
                  const Divider(height: 1.0),
                  const SizedBox(height: 12.0),
                  Column(
                    children: List<Widget>.generate(
                      widget.recipients.length,
                      (int index) {
                        final RecipientStat stat = widget.recipients[index];
                        final String txLabel = stat.transactionCount == 1
                            ? '1 transfer'
                            : '${stat.transactionCount} transfers';
                        return Padding(
                          padding: const EdgeInsets.symmetric(vertical: 6.0),
                          child: _LegendRow(
                            color: _colorForIndex(index),
                            name: stat.name,
                            subtitle: txLabel,
                            amountText: _formatEgp(stat.totalAmount),
                            percentageText:
                                '${stat.percentage.toStringAsFixed(1)}%',
                          ),
                        );
                      },
                    ),
                  ),
                ],
              ),
          ],
        ),
      ),
    );
  }
}

class _LegendRow extends StatelessWidget {
  final Color color;
  final String name;
  final String subtitle;
  final String amountText;
  final String percentageText;

  const _LegendRow({
    required this.color,
    required this.name,
    required this.subtitle,
    required this.amountText,
    required this.percentageText,
  });

  @override
  Widget build(BuildContext context) {
    return Row(
      children: <Widget>[
        Container(
          width: 12.0,
          height: 12.0,
          decoration: BoxDecoration(
            color: color,
            shape: BoxShape.circle,
          ),
        ),
        const SizedBox(width: 10.0),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: <Widget>[
              Text(
                name,
                style: const TextStyle(
                  fontSize: 14.0,
                  fontWeight: FontWeight.w600,
                  color: Daf3aTheme.textPrimary,
                ),
                overflow: TextOverflow.ellipsis,
              ),
              Text(
                subtitle,
                style: const TextStyle(
                  fontSize: 12.0,
                  color: Daf3aTheme.textMuted,
                ),
              ),
            ],
          ),
        ),
        const SizedBox(width: 8.0),
        Column(
          crossAxisAlignment: CrossAxisAlignment.end,
          children: <Widget>[
            Text(
              amountText,
              style: const TextStyle(
                fontSize: 14.0,
                fontWeight: FontWeight.bold,
                color: Daf3aTheme.textPrimary,
              ),
            ),
            Text(
              percentageText,
              style: TextStyle(
                fontSize: 12.0,
                fontWeight: FontWeight.w600,
                color: color,
              ),
            ),
          ],
        ),
      ],
    );
  }
}

class _EmptySpendingState extends StatelessWidget {
  const _EmptySpendingState();

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 24.0),
      child: Column(
        children: <Widget>[
          Container(
            padding: const EdgeInsets.all(14.0),
            decoration: const BoxDecoration(
              color: Daf3aTheme.background,
              shape: BoxShape.circle,
            ),
            child: const Icon(
              Icons.pie_chart_outline_rounded,
              size: 36.0,
              color: Daf3aTheme.primary,
            ),
          ),
          const SizedBox(height: 12.0),
          const Text(
            'No outgoing transfers yet',
            style: TextStyle(
              fontSize: 15.0,
              fontWeight: FontWeight.bold,
              color: Daf3aTheme.textPrimary,
            ),
          ),
          const SizedBox(height: 4.0),
          const Text(
            'Send money with Daf3a to see your spending breakdown by recipient.',
            textAlign: TextAlign.center,
            style: TextStyle(
              fontSize: 13.0,
              color: Daf3aTheme.textMuted,
            ),
          ),
        ],
      ),
    );
  }
}
