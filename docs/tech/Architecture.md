# アーキテクチャ設計

本アプリケーションでは、PDFファイルの効率的な編集と、将来的な機能拡張（注釈追加、フォーム編集、署名など）に対応するため、標準的な MVC (Model-View-Controller) パターンを採用し、各層の責務を明確に分離します。

## 1. ディレクトリ・パッケージ構造
標準的な Maven 構造および JavaFX のモジュール・システム（JPMS）に準拠した構成を採用します。

```
.
├── pom.xml                # プロジェクト構成 (Maven)
├── src
│   ├── main
│   │   ├── java
│   │   │   ├── module-info.java  # モジュール定義
│   │   │   └── net.hero.pdf.editor
│   │   │       ├── Main.java     # エントリーポイント
│   │   │       ├── model/        # ドメインモデル・ビジネスロジック
│   │   │       │   ├── document/  # PDFドキュメント、ページの定義
│   │   │       │   └── edit/      # 編集操作（テキスト追加、削除等）ロジック
│   │   │       ├── view/         # JavaFX FXML および カスタムコントロール
│   │   │       ├── controller/   # UI 制御（FXML Controller）
│   │   │       ├── service/      # PDF読み書き、ファイル入出力
│   │   │       └── util/         # 共通ユーティリティ（座標計算、フォント処理）
│   │   └── resources
│   │       └── net.hero.pdf.editor
│   │           ├── fxml/         # UI レイアウト
│   │           └── css/          # スタイルシート
│   └── test
│       └── java
│           └── net.hero.pdf.editor # ユニットテスト
```

## 2. 主要コンポーネントの責務

### 2.1 Model 層
- **PdfDocument**: PDFドキュメント全体の集約ルート。複数の PdfPage を管理します。
- **PdfPage**: 各ページの情報（テキスト、画像、注釈）を保持するクラス。
- **EditCommand**: テキスト挿入や削除などの編集操作を表すコマンドオブジェクト。Undo/Redo 機能を考慮。

### 2.2 View 層
- **JavaFX FXML**: `MainView.fxml`, `EditorPane.fxml` などにより、UI の構造を定義します。
- **PdfViewer**: PDFのレンダリング結果を表示するためのカスタムコントロール。

### 2.3 Controller 層
- **MainController**: メイン画面のイベント処理と Model のデータバインドを管理します。
- **ToolbarController**: 編集ツールの選択や設定を管理します。

### 2.4 Service 層
- **PdfService**: 標準 JDK の機能を活用し、PDF のバイナリ構造を解析・再構築（読み込み・保存）を担当します。外部ライブラリには依存しません。

## 3. 設計方針
- **データの不変性 (Immutability)**: 内部データモデルについては Java の `record` を活用し、不変性を担保することでデバッグの容易性を高めます。
- **リアクティブなUI更新**: JavaFX の `Property` や `ObservableList` を活用し、Model の変更が自動的に View に反映されるように設計します。
- **例外処理の統一化**: 外部API通信やファイルIOなど、失敗の可能性がある処理については、[例外処理方針](../tech/Error-Handling-Policy.md) に基づき一貫したエラーハンドリングを行います。
