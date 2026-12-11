<img src="docs/images/icon-512.png" width="96" alt="NeeChappy icon">

# NeeChappy (ねぇチャッピー)

NeeChappy is an Android app that opens voice mode in the ChatGPT app when you say the Japanese phrase 「ねえチャッピー」 ("nee chappy"). The phrase is recognized on the phone itself, and no audio is sent anywhere.

**NeeChappy is independent software made by an individual. It is not affiliated with, endorsed or sponsored by OpenAI.**

日本語: [README.md](README.md)

## Read this first

- **It works only while the screen is on and the phone is unlocked.**
- If you call it while the screen is off, ChatGPT opens, but voice mode starts only when you turn the screen on. NeeChappy waits 7 seconds, then goes back to listening.
- It has not been tried on a phone with a secure screen lock (PIN, pattern, fingerprint and so on).
- It opens voice mode through internal, undocumented behavior of the ChatGPT app. A ChatGPT update may break it.
- It has been checked only on an Xperia (Android 15) with ChatGPT 1.2026.328 and 1.2026.335.
- **Removing your screen lock is not recommended.** Without it, anyone who picks up the phone can see everything on it.

## What it does

- Say 「ねえチャッピー」 and pause briefly: a short tone plays and voice mode opens in the ChatGPT app. The recognizer often drops the leading 「ねえ」, so hearing just 「チャッピー」 also counts (saying only 「チャッピー」 opens it too). It does not react when the phrase is part of a longer sentence.
- Recognition runs only on the phone. NeeChappy does not have the Internet permission.
- You can change the phrase (Japanese, or Chinese/English).
- The tone and a vibration can each be switched on or off. Only the tone is on at first.
- A "Recently heard" card can show what was recognized, to see why a call was missed or why it woke unexpectedly. It is off at first.
- Test mode checks recognition without opening ChatGPT.

Japanese recognition does more work while people are talking nearby, so it can use more battery.

## Install

1. On the phone, open [Releases](https://github.com/poola-vii/NeeChappy/releases) in a browser and download `NeeChappy-1.0.0.apk`. Chrome may warn that the file might be harmful. Choose to download it anyway.
2. Open the downloaded APK. If Android asks, go to Settings and allow that browser to install unknown apps. If the install screen does not come back, open the APK again.
3. To check the file, compare its SHA-256 with the value on the Releases page.

- Requirements: Android 12L or later, an arm64 phone, and the official ChatGPT app, signed in.
- The APK is about 130 MB, because it contains the Japanese speech recognition model.
- To update, install the new APK over the old one.
- It installs as a separate app from the original GPTWake, so both can be installed. Running both at the same time has not been tried, so let only one of them listen.

## Use

1. Open NeeChappy. Follow the banner at the top: allow the microphone, notifications and "Display over other apps", and make ChatGPT the default assistant.
2. Press Start.
3. Say 「ねえチャッピー」 and pause briefly.

To change the phrase, choose a language in the "Wake word" card, enter the phrase and press Apply. "Reset to default" goes back to 「ねえチャッピー」.

## Privacy

- Microphone audio is used only to find the wake phrase on the phone. It is not recorded, stored or sent anywhere. NeeChappy does not have the Internet permission, so it cannot send it.
- "Recently heard", only when switched on, shows up to the last 10 things that were recognized. They stay in memory only and are never written to a file or a log. They are cleared when you switch it off or the app stops.
- "Recent events" on the screen records what the app did (started listening, opened ChatGPT and so on). It never contains recognized words. It stays in memory and in Android's system log only.
- Settings (the phrase, tone and vibration, whether to keep listening) are stored only on the phone.
- After the wake phrase, the ChatGPT app opens. The conversation from there is handled by the ChatGPT app; NeeChappy does not receive its contents.

## Questions and problems

Please use this repository's [Issues](https://github.com/poola-vii/NeeChappy/issues). I answer as far as I can, but cannot promise a reply or a fix. Issues are public, so please do not post personal information.

## About the name

- The name is ねぇチャッピー, written NeeChappy (one word) in English.
- It is independent software made by an individual, not affiliated with OpenAI. ChatGPT and OpenAI are trademarks of OpenAI.

## Original app and licenses

NeeChappy is a modified version of [GPTWake](https://github.com/suddenBook/GPTWake) v1.1.0 by Huixiaqing Liu (suddenBook), licensed under Apache-2.0.

- What changed: voice mode opens on current ChatGPT, and faster; Japanese phrases are recognized more reliably; an optional tone, vibration and "Recently heard" list; a new name, icon and default phrase. See [NOTICE](NOTICE) and the commit history. The first commit of this repository is GPTWake v1.1.0 unchanged.
- The source code is licensed under Apache-2.0 ([LICENSE](LICENSE)).
- **The Japanese speech recognition model (Moonshine Tiny Japanese) is not under Apache-2.0. It is under the Moonshine AI Community License** ([agreement](app/src/main/assets/ja/LICENSE), [notice](app/src/main/assets/ja/Notice.txt)). The model is inside the APK. It is not in this repository; a build from source downloads it first.
- Other components: sherpa-onnx (Apache-2.0), Silero VAD (MIT), Kuromoji with IPADIC, and the Chinese/English wake word model. See [NOTICE](NOTICE).

Japanese speech recognition: **Powered by Moonshine AI**

## Build from source

```bash
echo "sdk.dir=$ANDROID_HOME" > local.properties
./gradlew :app:testDebugUnitTest :app:assembleRelease
```

You need JDK 21, the Android SDK packages `platforms;android-37.0` and `build-tools;37.0.0`, and Bash, curl, tar, bzip2 and sha256sum. The first build downloads the Japanese model (about 46 MB) and checks its SHA-256. Release APKs are signed with [tools/sign-release.sh](tools/sign-release.sh); no key is stored in this repository.

For how it works, see GPTWake's [README](docs/GPTWake-README.md) and [Japanese recognition notes](docs/japanese.md). The source package stays `com.desmond.gptwake`, so changes from the original app are easy to bring in.
