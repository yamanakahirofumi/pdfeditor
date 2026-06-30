package net.hero.pdf.editor.model;

/**
 * PDFの文字列オブジェクトを表します。
 */
public record PdfString(String value, boolean hex) implements PdfObject {
    @Override
    public String toString() {
        if (hex) {
            return "<" + value + ">";
        } else {
            return "(" + value + ")";
        }
    }
}
