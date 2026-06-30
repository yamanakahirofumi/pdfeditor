package net.hero.pdf.editor.model;

/**
 * PDFのストリームオブジェクトを表します。
 */
public record PdfStream(PdfDictionary dictionary, byte[] data) implements PdfObject {
    @Override
    public String toString() {
        return dictionary.toString() + " stream ... endstream";
    }
}
