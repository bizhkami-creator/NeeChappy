# 静的レビュー（部分）

確認範囲はローカルで個別取得した主要 Java・Kotlin ソース、Manifest、ビルド設定とモデル取得スクリプト。重大な不審動作は発見していない。全体の安全性判断は保留。第三者のスクリプト・バイナリは実行していない。

- ソース Manifest に INTERNET なし。取得範囲で音声の外部送信、解析 SDK、実用認証情報を確認せず。ChatGPT への Intent に録音を添付しない。公式アプリの音声会話は外部通信を伴う。UI に GitHub リンクあり。
- RECORD_AUDIO、FOREGROUND_SERVICE、FOREGROUND_SERVICE_MICROPHONE、POST_NOTIFICATIONS、SYSTEM_ALERT_WINDOW は待機と起動用。VIBRATE は合図、RECEIVE_BOOT_COMPLETED は待機復元用。WAKE_LOCK は全ソースで使用箇所と必要性を再確認。不要なら削除。マージ済み Manifest は未確認。
- WakeService と ShimActivity は非公開。BootReceiver は起動アクションと設定を検査。任意の通知アクセスは BIND_NOTIFICATION_LISTENER_SERVICE で保護され、ChatGPT の音声通知を選別するが、権限自体は広い。初期試験では許可不要。既定アシスタント変更はロック時試験のみ検討。
- HeardLog は任意のメモリー履歴。WakeController は設定語をログ出力し、Measure には端末保護ストレージへの計測記録機能がある。通知アクション名やログの共有前に個人情報を除く。デバッグ版を常用・配布しない。
- Gradle は Google、Maven Central、Plugin Portal。固定版とローカル JAR を使用。debug.keystore がある場合の固定パスワードは開発専用。release は未署名。Wrapper は services.gradle.org、配布物 SHA-256 指定なし。gradlew に引数の eval あり。外部由来の環境変数や引数を渡さない。NeeChappy 公開ルートに .github は見当たらず。GPTWake 側に workflows あり、内容未確認。このフォークでは独自の Actions でビルドと公開を別ジョブに分ける。
- tools/fetch-japanese-deps.sh は k2-fsa/sherpa-onnx の GitHub Releases からモデルを HTTPS 取得し展開前と抽出後に SHA-256 照合。Moonshine Tiny Japanese は Moonshine AI Community License、Silero VAD は MIT。sherpa-onnx は Apache-2.0。Kuromoji/IPADIC 等は NOTICE 参照。LICENSE と NOTICE は保持し、完全版の third_party とモデル表示条件も維持する。
- ビルド前に未取得ソース、全ビルド入力、Actions、ライセンス原文を確認。Wrapper JAR と Gradle 配布物を公式チェックサムで照合。sherpa-onnx 1.13.4 の公式 AAR と同梱 JAR・ARM64 .so の一致、ELF 依存、追加バイナリ、モデル実体を確認する。重大な相違があれば停止する。実行時通信試験は未実施。
