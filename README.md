# Kira Yoshikage — Android voice assistant

Say **"Kira, open WhatsApp"** and Kira opens it. A Jarvis-style assistant for Android:
tap the glowing orb, speak, and Kira controls the phone. Built for Max; shareable to any Android phone.

## What it does (v1)
- 🎙️ Voice commands (tap orb) + typed commands, spoken replies (TTS)
- 📱 Open apps: WhatsApp, YouTube, Roblox, Chrome, Gmail, Maps, Spotify, Instagram, Photos, Camera, Settings — plus any installed app by its exact name
- 🖐️ Phone control via Accessibility: "go back", "home", "recents", "scroll down/up", "tap Search" (taps visible text)
- ⏰ "set timer 5 minutes", "set alarm 7 am", "what time is it", "what day is it"
- 🎨 Changeable UI color: tap a color dot (cyan, purple, green, orange, pink, gold, red) — Kira remembers your choice
- 🔵 Optional floating orb over other apps — tap it to call Kira from anywhere
- 🔒 Offline command brain: no API keys, no account, no analytics. Screen text never leaves the phone.

## Safety (by design)
Kira **never** reads passwords or OTPs, never auto-sends messages, never pays/buys, never deletes.
Sensitive buttons (Pay/Send/Delete…) are refused — you tap those yourself.

## Share it to another Android phone 📲
Anyone with an Android phone can use it — each phone sets up its own permissions, no account or sync in v1. (iPhone cannot run it — Apple blocks this kind of control.)

1. On GitHub, open this repo → **Actions** tab → latest green **Build Kira Yoshikage APK** run → download the **kira-yoshikage-debug-apk** artifact (or grab `app-debug.apk` from **Releases** if a release is published).
2. Send the APK to the other phone (WhatsApp/Drive/USB) and tap it to install. Android may ask to allow "install unknown apps" for the app you opened it from — allow it for this install.
3. Open **Kira Yoshikage**, allow microphone.
4. Tap **"1) Enable Kira control"** → Accessibility → Installed apps → **Kira Yoshikage Control** → ON. (Some phones: Settings → Accessibility → Installed apps.)
5. Optional: tap **"2) Floating orb"** and allow display over other apps.
6. Tap the orb: *"Kira, open WhatsApp."*

> Note: Play Protect may warn because the APK is a debug build signed outside the Play Store. That's expected for a personal build.

## Build it yourself
- **GitHub Actions (no PC needed):** every push builds a debug APK artifact automatically (`.github/workflows/build-apk.yml`).
- **Release:** push a tag like `v1.0` (or run the Release workflow manually) to publish the APK on the repo's Releases page for easy sharing.
- **Android Studio:** open this folder, let Gradle sync, Run ▶ on a connected Android phone (USB debugging on).

## Permissions explained
| Permission | Why |
|---|---|
| Microphone | Hear your commands |
| Accessibility (Kira Yoshikage Control) | Back/Home/Recents, scroll, tap named buttons |
| Display over other apps | Floating orb (optional) |

## Commands
`Kira, open WhatsApp` · `open YouTube/Roblox/Chrome/Gmail/Maps/Spotify/Instagram/Photos/Camera/Settings` ·
`go back` · `home` · `recents` · `scroll down` · `scroll up` · `tap <visible text>` ·
`set timer 5 minutes` · `set alarm 7 am` · `what time is it` · `stop`

## Roadmap
- Always-listening wake word ("Kira…") with a foreground service
- AI brain (user adds their own API key in settings — never hard-coded)
- Multi-step tasks ("open WhatsApp and tap Search"), routines, Telugu commands


Voice-first (v1.1): auto-listens on open and after replies; big 🎤 SPEAK button.
