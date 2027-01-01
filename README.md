# Kural Agent 5.3 | Setup and voice diagnostics

Kural is an Android voice assistant with local commands, on-device OCR and optional cloud features. This public source edition uses the example application ID `org.example.kural.agent`. It installs separately from private builds. Choose your own unique namespace before publishing an APK. Main screen controls are Listen and Stop. Long press Stop while idle to change setup. Long press Listen for manual research.

## Fix setup

Stop listening, hold Stop, then choose Fix setup. You can also open it from a completed test. Notification settings opens the Android switch for this package. If notifications are off on Android 13+, Listen once allows a single listening session after a warning. Stop it from the main screen. Notification actions and app-launch requests may be hidden.

Enable Kural Agent controls only if you want to give it accessibility access to read and control your screen. Check the connection after returning. Voice setup opens the speech engine settings, with a fallback to system settings. Install voice data requests the engine installer when available. Choose offline English and Tamil, try the sample buttons, then run the test again. An engine without verified offline voices may need additional downloads or a different engine.

Speech selection now tries other installed candidates and language variants, including English (India). The service can use a Tamil voice even if English is unavailable. Diagnostic reasons distinguish missing data, network-only voices, unsupported languages and selection failures. Offline samples do not use a cloud API.

## Self-test and report

On the idle home screen hold Stop, then tap Run Self-Test at the top of setup. You do not need a Gemini key or a running listener. If prompted, allow microphone access. The app opens and returns from an internal test page. Keep the test visible and wait for the two prompts. Say Hey Kural first and Battery when asked. Each prompt waits up to 7.5 seconds. Avoid tapping the temporary test button or editor.

The service checks accessibility by finding a known button inside Kural, pressing it and checking the callback, then writing only to the temporary test field. Missing access skips dependent checks. OCR uses generated English and Tamil text. The voice engine is checked for offline voice availability. No external chats, live screenshot, paid service, or messaging are needed. Stop or leaving the screen interrupts the run. Partial results remain available while the activity lives.

Review the report, then choose Share report to send plain text through Android or Save .txt to choose a file location. No automatic uploads. The report excludes raw audio, transcripts, credentials, private screen content, installed app lists, exception messages and device identifiers. If ChatGPT does not accept shared text, save the file and attach it in chat.

FAIL shows what to check next. SKIP means an optional or dependent test did not run. A successful internal launch is not proof that a background app launch or external text field will work. A passed wake test does not guarantee detection with the screen locked. Repeat in a quiet place if a phrase is missed.

## First session without an API key

1. Open Kural Agent and tap Listen. Under Screen controls, review and enable Kural Agent controls for cross-app typing, gestures or screen scanning. This permission can view and control screen content. Background app opening is optional and Android may require a notification tap.
2. Choose No key and allow the mic and notifications. This clears this app's Gemini credential. Wake detection and English commands use Vosk locally. Wait for “Yes?” after “Hey Kural”. Use one short command at a time.
3. Say “Research” or “Tamil question”. Kural stops its listener and opens Android dictation. Your speech service can use the internet. Check the transcript, optional memory and destination. Choose Open and fill to try one empty ChatGPT editor. Kural retries locating it briefly and checks text after one write. It does not send the request. If the app has multiple fields, an existing draft or no accessible input, return and choose Copy. Review the chat and send yourself.
4. Say “Chat voice” to open ChatGPT with the Kural mic released. Start ChatGPT Voice yourself. After ending it, return and tap Listen. To read an answer, share plain text to Read with Kural and tap Read aloud. Up to 3600 characters, offline TTS. A link alone is not the answer. Kural cannot fetch private ChatGPT replies in the background.
5. “Google search” or “YouTube search” opens the same dictation sheet. Tap the search destination after checking the query. “Personal memory” opens an encrypted profile you can edit or forget. Inclusion in a ChatGPT draft is opt-in. The prompt includes the saved text for review.
6. “Scan screen” on Android 11+ asks for confirmation, then uses local English and Tamil OCR and reads up to 900 characters. No screenshot is stored by this feature. Avoid private content. “Read screen” uses accessibility text. “Capture” separately asks Android to save a screenshot. Screen recording uses Android confirmation.
7. “Run steps”, wait for the prompt, then say “swipe up then swipe left”. Review and confirm. Up to five swipe/back steps. The agent checks accessible text, selection and geometry changes, waits up to three checks and stops on uncertain progress. An apparent change is not proof of success. Use only on non-sensitive screens. Never automate payments or destructive actions. Use Stop to cancel listening and recording.
8. Existing English controls include Open Chrome, Start typing, Search, Select all, Copy, Paste, Click, Swipe down and Go back. Physical confirmation is requested for clicks, paste, screenshots and sequences. Sensitive labels may be blocked. Standard keyboard input can be needed.

## Optional cloud mode

Use a fresh restricted Gemini key for conversational audio, online grounding and soft Achernar speech when available. Long press Stop while idle to configure. Gemini may bill for use. A Gemini key is not required for the separate ChatGPT handoff. Gemini model availability varies. Responses fall back to installed voices. Install English and Tamil voices first. Choosing a female voice depends on the installed engine. Android mic and accessibility permissions cannot be silently enabled.

After a wake, nearby speech, up to four recent turns and optional saved preferences go to Gemini. If enabled, web grounding can send queries to Google. The alternate model may omit saved preferences and grounding. Cloud voice activity waits about 20 seconds after each response, with up to 12 requests or five minutes per wake. End chat clears the current conversation. The microphone can remain active while locked. Do not dictate secrets. “Stop listening” is detected locally during Kural speech on a best effort basis. During blocking requests use the screen or notification Stop. No guarantee of recognition in noise.

## Scope

A phased prototype, not an unrestricted or general-purpose desktop agent. No autonomous ChatGPT account access, automatic sending, end-to-end semantic verification, universal app compatibility or guaranteed battery figures.
## Build and test
Linux with JDK 17, Android SDK platform and build tools 35.0.0, curl, sha256sum, zip and unzip. Set ANDROID_HOME and a private KS_PASS. Run bash build.sh. prepare.sh downloads pinned dependencies. Keep local.jks and its password private. Rebuilt apps use your own signature. Never commit signing credentials, private logs or screenshots. Run bash test.sh for local command and mocked HTTP tests. See LICENSE.txt and NOTICE.txt.
For local OCR fixture tests after prepare.sh, run bash testocr.sh with ImageMagick, Tesseract 5, Python Pillow with RAQM, DejaVu Sans and Noto Sans Tamil installed.

## Repository hygiene

The bundled PCM prompts are synthetic. To regenerate them, install espeakng-loader with Python 3.12 and run `python clips.py`. Signing keys and API credentials are not included. Do not publish runtime data. The self-test report belongs to the device owner. Review any report before sharing it.
