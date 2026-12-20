# 0.1 試作（未ビルド）

- app/build.gradle.kts で minSdk を32から29に変更。署名設定、ID、上流 versionName 1.0.0、target 36、compile 37、ARM64 指定を維持。0.1 は試作 APK のファイル名に使用。
- WakeService.java で録音権限を再確認し、API 29 のサービス開始を分岐。
- AudioStateMonitor.java で API 31 未満でも録音構成監視を登録できるよう変更。
- WakeController.java で API 29/30 の音声モード変化を毎秒確認し、会話終了時の通知漏れを補う。
- WakeFeedback.java で API 31 未満の振動取得に Vibrator を使用。
