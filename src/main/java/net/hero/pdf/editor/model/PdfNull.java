package net.hero.pdf.editor.model;

/**
 * PDFのnullオブジェクトを表します。
 */
public record PdfNull() implements PdfObject {
    public static final PdfNull INSTANCE = new PdfNull();

    @Override
    public String toString() {
        return "null";
    }
}
