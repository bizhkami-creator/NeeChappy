# v0.2 スマホだけで行う音声診断（全項目未確認）

旧版と署名が異なるため、設定を控えて NeeChappy v0.1 だけ削除後に導入する。公式 ChatGPT は残す。画面を点灯し、通話や録音中の他アプリを終了。ホームで日本語と「ねえチャッピー」を確認し「音声診断・個別テスト」を開く。A〜E の前に通常待機を停止する。権限許可後はボタンを再度押す。個別テスト中は画面を離れない。

1. A で5秒話す。PCM が80000まで進むか、声に合わせてメーターが動くか、最大値と OS 消音の有無を記録。0なら権限や初期化、数だけ増えて常に −100 dBFS なら無音入力を調べる。
2. B はメディア音量を小さくして録音し、5秒後に自分の声が聞こえるか確認。音が出ない場合は Bluetooth 等の出力先も確認。
3. C は「今日は晴れです」等の日本語を録音。文字と認識時間を記録。空の結果と例外を区別する。
4. D は「ねえ、チャッピー」だけを発声。表示文と判定を確認。別の言葉でも試し誤検出を記録。ChatGPT は開かない。
5. E は公式アプリの音声画面が開くか確認。通常のチャット画面だけなら失敗。会話を終了して診断に戻る。
6. F は重ねて表示を許可し、ホームのテストモードをオフにして開始。FGS true、KWS_LISTENING、モデル準備完了後に呼びかけて1秒以上黙る。VAD 区間数、認識時間、判定、検出・採用回数、公式アプリ表示、終了後の再待機を確認。前面とホームで比較し、最後に停止する。

各段階で「診断ログをコピー」を押し端末のメモへ貼る。認識文は含まれないため必要な箇所だけ手書きで追記する。表示の「処理終了」は成功判定を意味しない。最後のエラーは前の試験から残る場合がある。

# OPPO A5 2020 実機試験

全項目未実施。APK 検証済みかつ実機インストール承認後に実施。公式 ChatGPT にログインし単独で日本語ボイスが使えることを確認。端末が複数の場合は adb -s SERIAL を使用。

```bash
adb devices -l
adb shell getprop ro.product.model
adb shell getprop ro.build.version.sdk
adb shell getprop ro.product.cpu.abilist
sha256sum -c NeeChappy-Android10-arm64-v0.2.apk.sha256
adb install -r NeeChappy-Android10-arm64-v0.2.apk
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
