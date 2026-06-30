package net.hero.pdf.editor.model;

/**
 * PDFの名前オブジェクトを表します。 (例: /Type)
 */
public record PdfName(String name) implements PdfObject {
    @Override
    public String toString() {
        return "/" + name;
    }
}
