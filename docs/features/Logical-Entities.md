# 論理エンティティ

PDF内部構造を扱うための主要なデータモデルを定義します。

## 1. ドメインモデル

### 1.1 PdfDocument (集約ルート)
PDFドキュメント全体を表します。
- **属性**:
    - `file`: 読み込み元のファイルパス
    - `catalog`: PDFのルートオブジェクト (Catalog)
- **関連**:
    - `PdfObject` (1..*)

### 1.2 PdfObject
PDF内の個々の間接オブジェクト (Indirect Object) を表します。
- **属性**:
    - `objectId`: オブジェクト番号
    - `generationId`: 世代番号
    - `type`: オブジェクトの種類 (Dictionary, Array, Stream, Boolean, Numeric, String, Name, Null)
- **関連**:
    - `PdfObject` (参照関係)

### 1.3 PdfDictionary
キーと値のペアを持つオブジェクト。
- **属性**:
    - `entries`: Map<PdfName, PdfObject>

### 1.4 PdfArray
順序付けられたオブジェクトのリスト。
- **属性**:
    - `elements`: List<PdfObject>

## 2. 関係図 (クラス概念図)

```mermaid
classDiagram
    class PdfDocument {
        +File file
        +PdfDictionary catalog
    }
    class PdfObject {
        <<abstract>>
        +int objectId
        +int generationId
    }
    class PdfDictionary {
        +Map entries
    }
    class PdfArray {
        +List elements
    }
    PdfDocument "1" -- "*" PdfObject
    PdfObject <|-- PdfDictionary
    PdfObject <|-- PdfArray
```
