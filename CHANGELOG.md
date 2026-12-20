# v0.2 音声診断版（実機未検証）

- 非公開の診断画面にマイク入力、PCM、VAD、モデル、判定、時間、メモリ、エラー、権限、サービス状態を表示。
- A〜F の独立試験と認識文を含めない診断コピーを追加。
- versionCode 2。モデルと一致条件は維持。署名変更のため v0.1 からの上書き不可。

# 0.1 試作（未ビルド）

- app/build.gradle.kts で minSdk を32から29に変更。署名設定、ID、上流 versionName 1.0.0、target 36、compile 37、ARM64 指定を維持。0.1 は試作 APK のファイル名に使用。
- WakeService.java で録音権限を再確認し、API 29 のサービス開始を分岐。
- AudioStateMonitor.java で API 31 未満でも録音構成監視を登録できるよう変更。
- WakeController.java で API 29/30 の音声モード変化を毎秒確認し、会話終了時の通知漏れを補う。
- WakeFeedback.java で API 31 未満の振動取得に Vibrator を使用。
