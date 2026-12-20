# OPPO A5 2020 実機試験

全項目未実施。APK 検証済みかつ実機インストール承認後に実施。公式 ChatGPT にログインし単独で日本語ボイスが使えることを確認。端末が複数の場合は adb -s SERIAL を使用。

```bash
adb devices -l
adb shell getprop ro.product.model
adb shell getprop ro.build.version.sdk
adb shell getprop ro.product.cpu.abilist
sha256sum -c NeeChappy-Android10-arm64-v0.1.apk.sha256
adb install -r NeeChappy-Android10-arm64-v0.1.apk
adb shell am start -n io.github.poolavii.neechappy/com.desmond.gptwake.MainActivity
```

1. API 29、arm64-v8a を確認し上記でインストール。失敗時はエラー全文を保存。署名相違時は既存アプリを削除せず停止。
2. 起動して初期画面とクラッシュ有無を確認。
3. マイク拒否時に録音しないことを確認後、許可する。API 29 では通知の実行時許可不要。
4. 「他のアプリの上に表示」を許可して戻り、状態反映を確認。ColorOS 設定の名称と初期値を記録。
5. 日本語の待機を開始し、通知と KWS_LISTENING を確認。ホームへ戻る。
6. 「ねえ、チャッピー」と呼び間を置く。検出時刻、合図、誤反応を記録。
7. ChatGPT のボイス画面と VOICE_CONFIRMED を確認。通常画面やタイムアウトは失敗。
8. 日本語で質問し応答と追質問を確認。マイク競合を記録。
9. 公式アプリで会話終了。VOICE_ENDED を確認。
10. 手操作なしで KWS_LISTENING に戻り、次の発話を検出できることを確認。復帰秒数を記録。
11. 6〜10を連続10回実施。各回の検出、音声起動、会話、復帰を別々に記録。全段階成功数を10で割る。
12. 30分待機。画面消灯前後と終了時に通知、プロセス、誤検出、再起動有無を記録。終了後に再度呼びかける。停止時は ColorOS のアプリ別バックグラウンド許可・自動起動・電池制限を一項目ずつ確認し再試験。ロック時は必要に応じて公式 ChatGPT を既定アシスタントに設定し、解除要求を記録。セキュリティ設定は迂回しない。
13. 開始・5・15・30分時と会話中に下記で PSS、CPU、電池温度、熱状態を記録。電池温度を CPU 温度と扱わない。異常発熱時は中止。最後に通知から停止し録音終了を確認。

```bash
adb shell dumpsys meminfo io.github.poolavii.neechappy
adb shell dumpsys cpuinfo | grep neechappy
adb shell dumpsys battery | grep temperature
adb shell dumpsys thermalservice
adb logcat -v threadtime -d GPTWAKE:V AndroidRuntime:E ActivityTaskManager:W ActivityManager:W PackageManager:W '*:S' > neechappy-error.log
```

再現前から採取する場合は -d を外し別端末で実行して Ctrl+C で終了。ログ共有前に設定語、通知、識別情報を削除。追加回帰試験として API 30、31、33、34 以上で起動、権限取消、会話復帰を確認する。
