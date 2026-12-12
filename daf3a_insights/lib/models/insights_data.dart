import 'dart:convert';

enum TransactionType { sent, received }

class TransactionItem {
  final int id;
  final String counterparty;
  final double amount;
  final TransactionType type;
  final int timestamp;

  const TransactionItem({
    required this.id,
    required this.counterparty,
    required this.amount,
    required this.type,
    required this.timestamp,
  });

  DateTime get dateTime => DateTime.fromMillisecondsSinceEpoch(timestamp);

  factory TransactionItem.fromJson(Map<String, dynamic> json) {
    final String rawType = (json['type'] ?? 'SENT').toString().toUpperCase();
    return TransactionItem(
      id: (json['id'] as num?)?.toInt() ?? 0,
      counterparty: (json['counterparty'] ?? 'Unknown').toString(),
      amount: (json['amount'] as num?)?.toDouble() ?? 0.0,
      type: rawType == 'RECEIVED'
          ? TransactionType.received
          : TransactionType.sent,
      timestamp: (json['timestamp'] as num?)?.toInt() ?? 0,
    );
  }
}

class InsightsPayload {
  final int userId;
  final String username;
  final double balance;
  final List<TransactionItem> transactions;

  const InsightsPayload({
    required this.userId,
    required this.username,
    required this.balance,
    required this.transactions,
  });

  factory InsightsPayload.fromJson(Map<String, dynamic> json) {
    final List<dynamic> rawList =
        (json['transactions'] as List<dynamic>?) ?? <dynamic>[];
    final List<TransactionItem> parsedTransactions = rawList
        .whereType<Map<String, dynamic>>()
        .map(TransactionItem.fromJson)
        .toList();

    return InsightsPayload(
      userId: (json['userId'] as num?)?.toInt() ?? 0,
      username: (json['username'] ?? 'User').toString(),
      balance: (json['balance'] as num?)?.toDouble() ?? 0.0,
      transactions: parsedTransactions,
    );
  }

  factory InsightsPayload.fromRawJson(String rawJson) {
    final dynamic decoded = jsonDecode(rawJson);
    if (decoded is Map<String, dynamic>) {
      return InsightsPayload.fromJson(decoded);
    }
    return const InsightsPayload(
      userId: 0,
      username: 'User',
      balance: 0,
      transactions: <TransactionItem>[],
    );
  }
}
