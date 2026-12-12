import 'dart:convert';
import 'package:flutter/services.dart';

class IntentPayloadResult {
  final String rawJson;
  final bool isLiveData;

  const IntentPayloadResult({
    required this.rawJson,
    required this.isLiveData,
  });
}

class IntentBridge {
  static const MethodChannel _channel =
      MethodChannel('com.daf3a.insights/intent');

  /// Fetches the JSON payload passed from Daf3a's HomeActivity Intent.
  /// Falls back to realistic sample data when opened standalone.
  static Future<IntentPayloadResult> getInitialPayload() async {
    try {
      final String? payload =
          await _channel.invokeMethod<String>('getInitialPayload');
      if (payload != null && payload.trim().isNotEmpty) {
        return IntentPayloadResult(rawJson: payload, isLiveData: true);
      }
    } on PlatformException {
      // Fallback to sample payload below
    } on MissingPluginException {
      // Running in unit tests or non-Android platform
    }

    return IntentPayloadResult(
      rawJson: samplePayloadJson(),
      isLiveData: false,
    );
  }

  /// Listens for new payloads delivered via Android's onNewIntent (singleTop).
  static void listenForUpdates(void Function(String rawJson) onPayload) {
    _channel.setMethodCallHandler((MethodCall call) async {
      if (call.method == 'onNewPayload' && call.arguments is String) {
        final String payload = call.arguments as String;
        if (payload.trim().isNotEmpty) {
          onPayload(payload);
        }
      }
    });
  }

  /// Sample payload matching the shared Daf3a JSON contract for standalone previews.
  static String samplePayloadJson() {
    final int now = DateTime.now().millisecondsSinceEpoch;
    const int dayMs = 24 * 60 * 60 * 1000;

    return jsonEncode(<String, dynamic>{
      'userId': 1,
      'username': 'Demo User',
      'balance': 3450,
      'transactions': <Map<String, dynamic>>[
        {
          'id': 101,
          'counterparty': 'Ahmed',
          'amount': 450,
          'type': 'SENT',
          'timestamp': now - dayMs,
        },
        {
          'id': 102,
          'counterparty': 'Shahd',
          'amount': 800,
          'type': 'RECEIVED',
          'timestamp': now - (2 * dayMs),
        },
        {
          'id': 103,
          'counterparty': 'Hisham',
          'amount': 300,
          'type': 'SENT',
          'timestamp': now - (3 * dayMs),
        },
        {
          'id': 104,
          'counterparty': 'Ahmed',
          'amount': 250,
          'type': 'SENT',
          'timestamp': now - (5 * dayMs),
        },
      ],
    });
  }
}
