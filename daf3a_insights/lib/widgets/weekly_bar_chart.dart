import 'package:fl_chart/fl_chart.dart';
import 'package:flutter/material.dart';
import '../services/analytics_calculator.dart';
import '../theme/daf3a_theme.dart';

class WeeklyBarChart extends StatelessWidget {
  final List<DailyActivity> weeklyActivity;

  const WeeklyBarChart({
    super.key,
    required this.weeklyActivity,
  });

  bool get _hasActivity {
    for (final DailyActivity day in weeklyActivity) {
      if (day.sentAmount > 0 || day.receivedAmount > 0) {
        return true;
      }
    }
    return false;
  }

  double _computeMaxY() {
    double maxVal = 0.0;
    for (final DailyActivity day in weeklyActivity) {
      if (day.sentAmount > maxVal) {
        maxVal = day.sentAmount;
      }
      if (day.receivedAmount > maxVal) {
        maxVal = day.receivedAmount;
      }
    }
    if (maxVal <= 0) {
      return 100.0;
    }
    return (maxVal * 1.25).ceilToDouble();
  }

  String _formatAxisValue(double value) {
    if (value >= 1000) {
      final double k = value / 1000.0;
      return k == k.truncateToDouble()
          ? '${k.toInt()}k'
          : '${k.toStringAsFixed(1)}k';
    }
    return value.toInt().toString();
  }

  @override
  Widget build(BuildContext context) {
    final double maxY = _computeMaxY();

    return Card(
      child: Padding(
        padding: const EdgeInsets.all(20.0),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: <Widget>[
            const Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              crossAxisAlignment: CrossAxisAlignment.start,
              children: <Widget>[
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: <Widget>[
                      Text(
                        'Weekly Activity',
                        style: TextStyle(
                          fontSize: 18.0,
                          fontWeight: FontWeight.bold,
                          color: Daf3aTheme.primary,
                        ),
                      ),
                      SizedBox(height: 4.0),
                      Text(
                        'Sent vs. received over the last 7 days',
                        style: TextStyle(
                          fontSize: 13.0,
                          color: Daf3aTheme.textMuted,
                        ),
                      ),
                    ],
                  ),
                ),
                SizedBox(width: 8.0),
                Row(
                  children: <Widget>[
                    _ChartLegendDot(
                      color: Daf3aTheme.sentColor,
                      label: 'Sent',
                    ),
                    SizedBox(width: 10.0),
                    _ChartLegendDot(
                      color: Daf3aTheme.receivedColor,
                      label: 'Received',
                    ),
                  ],
                ),
              ],
            ),
            const SizedBox(height: 20.0),
            if (!_hasActivity)
              const _EmptyWeeklyState()
            else
              SizedBox(
                height: 210.0,
                child: BarChart(
                  BarChartData(
                    maxY: maxY,
                    alignment: BarChartAlignment.spaceAround,
                    barTouchData: BarTouchData(
                      enabled: true,
                      touchTooltipData: BarTouchTooltipData(
                        getTooltipColor: (BarChartGroupData group) =>
                            Daf3aTheme.primary,
                        getTooltipItem: (
                          BarChartGroupData group,
                          int groupIndex,
                          BarChartRodData rod,
                          int rodIndex,
                        ) {
                          final String label =
                              rodIndex == 0 ? 'Sent' : 'Received';
                          return BarTooltipItem(
                            '$label\nEGP ${rod.toY.toStringAsFixed(0)}',
                            const TextStyle(
                              color: Colors.white,
                              fontWeight: FontWeight.bold,
                              fontSize: 12.0,
                            ),
                          );
                        },
                      ),
                    ),
                    gridData: const FlGridData(
                      show: true,
                      drawVerticalLine: false,
                    ),
                    borderData: FlBorderData(show: false),
                    titlesData: FlTitlesData(
                      topTitles: const AxisTitles(
                        sideTitles: SideTitles(showTitles: false),
                      ),
                      rightTitles: const AxisTitles(
                        sideTitles: SideTitles(showTitles: false),
                      ),
                      leftTitles: AxisTitles(
                        sideTitles: SideTitles(
                          showTitles: true,
                          reservedSize: 38.0,
                          getTitlesWidget: (double value, TitleMeta meta) {
                            return Padding(
                              padding: const EdgeInsets.only(right: 6.0),
                              child: Text(
                                _formatAxisValue(value),
                                style: const TextStyle(
                                  fontSize: 11.0,
                                  color: Daf3aTheme.textMuted,
                                ),
                                textAlign: TextAlign.right,
                              ),
                            );
                          },
                        ),
                      ),
                      bottomTitles: AxisTitles(
                        sideTitles: SideTitles(
                          showTitles: true,
                          reservedSize: 28.0,
                          getTitlesWidget: (double value, TitleMeta meta) {
                            final int index = value.toInt();
                            if (index < 0 || index >= weeklyActivity.length) {
                              return const SizedBox.shrink();
                            }
                            return Padding(
                              padding: const EdgeInsets.only(top: 8.0),
                              child: Text(
                                weeklyActivity[index].label,
                                style: const TextStyle(
                                  fontSize: 11.0,
                                  fontWeight: FontWeight.w600,
                                  color: Daf3aTheme.textMuted,
                                ),
                              ),
                            );
                          },
                        ),
                      ),
                    ),
                    barGroups: List<BarChartGroupData>.generate(
                      weeklyActivity.length,
                      (int index) {
                        final DailyActivity day = weeklyActivity[index];
                        return BarChartGroupData(
                          x: index,
                          barsSpace: 4.0,
                          barRods: <BarChartRodData>[
                            BarChartRodData(
                              toY: day.sentAmount,
                              color: Daf3aTheme.sentColor,
                              width: 8.0,
                              borderRadius: const BorderRadius.vertical(
                                top: Radius.circular(4.0),
                              ),
                            ),
                            BarChartRodData(
                              toY: day.receivedAmount,
                              color: Daf3aTheme.receivedColor,
                              width: 8.0,
                              borderRadius: const BorderRadius.vertical(
                                top: Radius.circular(4.0),
                              ),
                            ),
                          ],
                        );
                      },
                    ),
                  ),
                ),
              ),
          ],
        ),
      ),
    );
  }
}

class _ChartLegendDot extends StatelessWidget {
  final Color color;
  final String label;

  const _ChartLegendDot({
    required this.color,
    required this.label,
  });

  @override
  Widget build(BuildContext context) {
    return Row(
      mainAxisSize: MainAxisSize.min,
      children: <Widget>[
        Container(
          width: 10.0,
          height: 10.0,
          decoration: BoxDecoration(
            color: color,
            shape: BoxShape.circle,
          ),
        ),
        const SizedBox(width: 4.0),
        Text(
          label,
          style: const TextStyle(
            fontSize: 12.0,
            fontWeight: FontWeight.w600,
            color: Daf3aTheme.textMuted,
          ),
        ),
      ],
    );
  }
}

class _EmptyWeeklyState extends StatelessWidget {
  const _EmptyWeeklyState();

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
              Icons.bar_chart_rounded,
              size: 36.0,
              color: Daf3aTheme.primary,
            ),
          ),
          const SizedBox(height: 12.0),
          const Text(
            'No activity in the last 7 days',
            style: TextStyle(
              fontSize: 15.0,
              fontWeight: FontWeight.bold,
              color: Daf3aTheme.textPrimary,
            ),
          ),
          const SizedBox(height: 4.0),
          const Text(
            'Your daily sent and received transfers will appear here.',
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
