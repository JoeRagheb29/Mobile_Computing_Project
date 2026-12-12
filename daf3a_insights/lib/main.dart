import 'package:flutter/material.dart';
import 'screens/insights_screen.dart';
import 'theme/daf3a_theme.dart';

void main() {
  runApp(const MyApp());
}

class MyApp extends StatelessWidget {
  const MyApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Daf3a Insights',
      debugShowCheckedModeBanner: false,
      theme: Daf3aTheme.lightTheme,
      home: const InsightsScreen(),
    );
  }
}
