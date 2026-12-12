import 'package:flutter/material.dart';

/// Shared visual theme for Daf3a Insights, matching the Daf3a Android wallet.
class Daf3aTheme {
  Daf3aTheme._();

  // Brand colors matching Daf3a Android (Daf3aPrimary, Daf3aSecondary, Daf3aBackground)
  static const Color primary = Color(0xFF1B4D3E); // Deep Fintech Green
  static const Color secondary = Color(0xFF2E8B57); // Emerald Accent
  static const Color background = Color(0xFFF4F7F6); // Soft Off-White
  static const Color cardSurface = Colors.white;

  // Semantic transfer colors matching Daf3a TransactionHistoryScreen
  static const Color sentColor = Color(0xFFD32F2F);
  static const Color sentSurface = Color(0xFFFDECEA);
  static const Color receivedColor = Color(0xFF2E7D32);
  static const Color receivedSurface = Color(0xFFE8F5E9);

  // Neutral text colors
  static const Color textPrimary = Color(0xFF1A2421);
  static const Color textMuted = Color(0xFF6B7280);

  // Shared corner radii matching Daf3a Android cards and buttons
  static const double cardRadius = 16.0;
  static const double buttonRadius = 12.0;

  static ThemeData get lightTheme {
    return ThemeData(
      colorScheme: ColorScheme.fromSeed(
        seedColor: primary,
        primary: primary,
        secondary: secondary,
        surface: cardSurface,
      ),
      scaffoldBackgroundColor: background,
      useMaterial3: true,
      visualDensity: VisualDensity.adaptivePlatformDensity,
      appBarTheme: const AppBarTheme(
        backgroundColor: primary,
        foregroundColor: Colors.white,
        elevation: 0,
        centerTitle: false,
        titleTextStyle: TextStyle(
          fontSize: 20.0,
          fontWeight: FontWeight.bold,
          color: Colors.white,
        ),
      ),
      cardTheme: CardThemeData(
        color: cardSurface,
        elevation: 2.0,
        margin: EdgeInsets.zero,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(cardRadius),
        ),
      ),
      elevatedButtonTheme: ElevatedButtonThemeData(
        style: ElevatedButton.styleFrom(
          backgroundColor: primary,
          foregroundColor: Colors.white,
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(buttonRadius),
          ),
          textStyle: const TextStyle(
            fontSize: 16.0,
            fontWeight: FontWeight.bold,
          ),
        ),
      ),
    );
  }
}
