IM App Icon Package

Files included:
- svg/im_icon_v3.svg                Editable SVG source
- im_icon_1024.png                  Master 1024x1024 PNG
- ios/                              Common iOS icon sizes
- android/                          Common Android launcher sizes
- web/                              Web icons (192, 512)
- flutter/flutter_launcher_icons.yaml

Recommended Flutter setup:
1. Copy im_icon_1024.png to: assets/app_icons/im_icon_1024.png
2. Copy flutter/flutter_launcher_icons.yaml content into your pubspec.yaml
   or merge the flutter_launcher_icons section into pubspec.yaml
3. Run:
   flutter pub get
   dart run flutter_launcher_icons

Notes:
- iOS app icons should not use transparency.
- This SVG is a clean vector reconstruction based on the chosen concept.
- If you want, the next iteration can make the bubble more geometric, softer, or more brand-like.
