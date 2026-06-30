package net.hero.pdf.editor.model;

/**
 * 解析に失敗した、または非サポート形式のPDFオブジェクトを表します。
 */
public record PdfMalformedObject(String message, String rawData) implements PdfObject {
    @Override
    public String toString() {
        return "Malformed: " + message;
    }
}
