import 'package:flutter_test/flutter_test.dart';
import 'package:zchat/main.dart';

void main() {
  testWidgets('app can render', (tester) async {
    await tester.pumpWidget(const ZChatApp());
    expect(find.text('ZChat Mobile'), findsOneWidget);
  });
}
