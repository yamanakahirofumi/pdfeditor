package net.hero.pdf.editor.model;

/**
 * PDFの数値オブジェクトを表します。
 */
public record PdfNumeric(double value) implements PdfObject {
    @Override
    public String toString() {
        if (value == (long) value) {
            return String.valueOf((long) value);
        } else {
            return String.valueOf(value);
        }
    }

    public int intValue() {
        return (int) value;
    }

    public long longValue() {
        return (long) value;
    }
}
