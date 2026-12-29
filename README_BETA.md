# Hyper Launcher v3 Beta

Fork of [Hyper Launcher v3](https://github.com/ashmeet-op/Hyper_Launcher_v3) (LGPL-3.0),
itself based on MojoLauncher / PojavLauncher. All upstream credits and the
LGPL-3.0 license are retained; see README.md and LICENSE.

Changes in this Beta fork:
- App display name: **Hyper Launcher v3 Beta**
- Top-bar server button changed into a **Multiplayer** button (original
  people/network icon inspired by Zalith Launcher 2's multiplayer symbol;
  no Zalith asset copied — Zalith Launcher 2 is GPL-3.0)
- New **TikTok LIVE** top-bar button (TikTok note mark via Simple Icons,
  CC0-1.0; TikTok is a ByteDance trademark, used only to identify the
  button) opening a guide screen with a background foreground service.
  No RTMP encoder yet — streaming runs in the TikTok app or LIVE Studio/OBS.
- Hyper Rust Horizon direct launch and Mojo custom-controls import kept,
  including the 32-bit armeabi-v7a build for low-end phones.

## TikTok LIVE in-game bubble
Floating bubble inside the game (Rust Horizon + Java): drag to move, tap to
change size/resolution (Small/Medium/Large + slider) and opacity slider.
Position/size/opacity saved. In-activity overlay, so no
SYSTEM_ALERT_WINDOW ("Display over other apps") permission is needed
(Android Go blocks that); it shows only inside the game. No RTMP encoder
yet: viewer count is a placeholder, LIVE runs in the TikTok app/LIVE Studio.
Toggle + sliders + reset position are on the TikTok LIVE screen.

## Low-end optimization (2026-12-28)
- APK: minified/shrunk non-debuggable build, other-CPU JRE binaries removed
  (armeabi-v7a only), English resources only.
- Main launcher UI: liquid-glass/background blur off by default (one-time
  migration), background image capped at 1280x720. Non-debuggable build is
  much faster than the previous debug build on low-end phones.

## Full build (2026-12-29.3)
Stephen asked for full build like upstream Hyper (~100 MB+): non-minified
debug build, all JRE binaries and locales restored, armeabi-v7a only.
The minified/shrunk build broke Rust runtime and TikTok sign-in rendered
blank; TikTok WebView now uses mobile Chrome UA and allows TikTok
CDN/captcha/auth domains, with loading/error retry.
