package net.hero.pdf.editor.model;

/**
 * PDFの真偽値オブジェクトを表します。
 */
public record PdfBoolean(boolean value) implements PdfObject {
    public static final PdfBoolean TRUE = new PdfBoolean(true);
    public static final PdfBoolean FALSE = new PdfBoolean(false);

    @Override
    public String toString() {
        return String.valueOf(value);
    }
}
