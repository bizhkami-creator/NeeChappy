# NeeChappy Android 10 対応試作 0.2

bizhkami-creator/NeeChappy の android10-compat ブランチ。元の main は c43b548。初版の変更対象5ファイルは変更前に v1.0.0 と照合。診断版は 5b289fe を基準に作成。実機未検証。ビルドの成否は GitHub Actions で確認してください。

## 判定

[NeeChappy v1.0.0](https://github.com/poola-vii/NeeChappy/releases) と [GPTWake v1.1.0](https://github.com/suddenBook/GPTWake/releases) はいずれもソース Apache-2.0、minSdk 32、targetSdk 36、compileSdk 37。API 29 は元の対象外。手元の配布 APK の破損や署名は未調査。API 29 への移植は見込みあり。実機動作は未確認。

AGP 9.3.1 の組み込み Kotlin、Compose コンパイラプラグイン 2.4.10、Gradle 9.6.1、実行 JDK 21、Java/Kotlin 出力 17。Compose UI の要件で compileSdk 37 を維持。targetSdk を下げる必要は見つからない。ARM64 専用。sherpa-onnx 1.13.4 の JAR と .so は上流同梱。ELF の Android API 要件、依存シンボル、実際のロードと推論は未確認。非互換なら同一リリースから API 29 向けに JNI と Java 側を組で再ビルドして検証する。

## 動作と注意点

- 画面から権限を許可し、継続通知付きサービスで AudioRecord を使用。通知から停止可能。起動時復元は BootReceiver と内部 ShimActivity に依存。電池最適化や ColorOS が停止する可能性がある。自動起動を保証しない。
- API 29 は通常の startForeground、30 以上は microphone 型。31 未満は録音構成コールバックに加え、サービスの既存スケジューラで毎秒モード変化を検知。消費電力は要測定。31 以上は元のリスナーと VibratorManager を維持。動的配色は既存の31以上分岐。33以上の通知許可と振動属性、34以上で必要なマイク用サービス権限と型宣言を維持。
- オーバーレイは Settings.canDrawOverlays と専用設定画面で許可確認。バックグラウンド起動に使用。新規の常駐表示は追加していない。ColorOS のフローティング表示とバックグラウンド画面起動は別途検証する。
- 日本語は Silero VAD、Moonshine Tiny Japanese、Kuromoji を維持。検出後にマイクを解放。公開かつ権限不要の AssistantActivity を試し、失敗時は com.openai.chatgpt 限定の https://chat.com/?mode=voice に公式ショートカット相当の extra を付与。アプリ内部仕様の変更に弱い。ChatGPT 側の通信とアカウントが必要。
- 通話モードと録音構成の両方で会話開始を推定。両方が消えて約1.5秒後に再確認しマイクを再取得。OS が他アプリの録音情報を隠す場合、開始の誤判定や早期復帰があり得る。起動失敗による待機復帰と成功を区別する。

## ローカルでの再ビルド

JDK 21、Android SDK platforms;android-37.0、build-tools;37.0.0、platform-tools、bash、curl、tar、bzip2、sha256sum を用意。

```bash
git clone -b android10-compat https://github.com/bizhkami-creator/NeeChappy.git
cd NeeChappy
```

SECURITY_REVIEW.md の未確認項目を確認後、ANDROID_HOME と JAVA_HOME を設定して実行する。独立したユーザー環境でローカルデバッグ鍵を生成し、上流の署名鍵は使用しない。

```bash
set -euo pipefail
test ! -e debug.keystore
export ANDROID_USER_HOME="$(mktemp -d)"
bash gradlew --no-daemon :app:lintDebug :app:testDebugUnitTest :app:assembleDebug 2>&1 | tee build.log
apk=NeeChappy-Android10-arm64-v0.2.apk
cp app/build/outputs/apk/debug/app-debug.apk "$apk"
bt="$ANDROID_HOME/build-tools/37.0.0"
"$bt/aapt" dump badging "$apk" | tee badging.txt
"$bt/aapt" dump permissions "$apk" | tee permissions.txt
"$bt/apksigner" verify --min-sdk-version 29 --verbose --print-certs "$apk" | tee signature.txt
unzip -Z1 "$apk" | grep '^lib/'
sha256sum "$apk" | tee "$apk.sha256"
```

実測で package io.github.poolavii.neechappy、sdkVersion 29、targetSdkVersion 36、arm64-v8a のみ、署名検証成功と権限を確認。鍵は ANDROID_USER_HOME 内で非公開保管し更新時は再利用。同一 ID の別署名版は上書き不可。自動削除しない。
