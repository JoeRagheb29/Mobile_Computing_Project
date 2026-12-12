import 'package:flutter/material.dart';
import 'package:fluttertoast/fluttertoast.dart';
import '../services/analytics_calculator.dart';
import '../theme/daf3a_theme.dart';

class TopContactsList extends StatelessWidget {
  final List<RecipientStat> contacts;

  const TopContactsList({
    super.key,
    required this.contacts,
  });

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

  void _showContactToast(RecipientStat contact) {
    final String txLabel = contact.transactionCount == 1
        ? '1 transfer'
        : '${contact.transactionCount} transfers';
    Fluttertoast.showToast(
      msg: '${contact.name}: ${_formatEgp(contact.totalAmount)} ($txLabel)',
      toastLength: Toast.LENGTH_SHORT,
      gravity: ToastGravity.BOTTOM,
    );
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
              'Top Contacts',
              style: TextStyle(
                fontSize: 18.0,
                fontWeight: FontWeight.bold,
                color: Daf3aTheme.primary,
              ),
            ),
            const SizedBox(height: 4.0),
            const Text(
              'Most frequent transfer partners by total volume',
              style: TextStyle(
                fontSize: 13.0,
                color: Daf3aTheme.textMuted,
              ),
            ),
            const SizedBox(height: 12.0),
            if (contacts.isEmpty)
              const _EmptyContactsState()
            else
              ListView.separated(
                shrinkWrap: true,
                physics: const NeverScrollableScrollPhysics(),
                itemCount: contacts.length,
                separatorBuilder: (BuildContext context, int index) {
                  return const Divider(height: 1.0);
                },
                itemBuilder: (BuildContext context, int index) {
                  final RecipientStat contact = contacts[index];
                  final String initial = contact.name.trim().isNotEmpty
                      ? contact.name.trim()[0].toUpperCase()
                      : '?';
                  final String txLabel = contact.transactionCount == 1
                      ? '1 transfer'
                      : '${contact.transactionCount} transfers';

                  return ListTile(
                    contentPadding: const EdgeInsets.symmetric(vertical: 4.0),
                    leading: CircleAvatar(
                      backgroundColor: Daf3aTheme.primary,
                      foregroundColor: Colors.white,
                      child: Text(
                        initial,
                        style: const TextStyle(fontWeight: FontWeight.bold),
                      ),
                    ),
                    title: Text(
                      contact.name,
                      style: const TextStyle(
                        fontSize: 15.0,
                        fontWeight: FontWeight.w600,
                        color: Daf3aTheme.textPrimary,
                      ),
                    ),
                    subtitle: Text(
                      txLabel,
                      style: const TextStyle(
                        fontSize: 12.0,
                        color: Daf3aTheme.textMuted,
                      ),
                    ),
                    trailing: Text(
                      _formatEgp(contact.totalAmount),
                      style: const TextStyle(
                        fontSize: 15.0,
                        fontWeight: FontWeight.bold,
                        color: Daf3aTheme.primary,
                      ),
                    ),
                    onTap: () => _showContactToast(contact),
                  );
                },
              ),
          ],
        ),
      ),
    );
  }
}

class _EmptyContactsState extends StatelessWidget {
  const _EmptyContactsState();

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
              Icons.people_outline_rounded,
              size: 36.0,
              color: Daf3aTheme.primary,
            ),
          ),
          const SizedBox(height: 12.0),
          const Text(
            'No contacts yet',
            style: TextStyle(
              fontSize: 15.0,
              fontWeight: FontWeight.bold,
              color: Daf3aTheme.textPrimary,
            ),
          ),
          const SizedBox(height: 4.0),
          const Text(
            'Your most frequent Daf3a recipients will appear here.',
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
