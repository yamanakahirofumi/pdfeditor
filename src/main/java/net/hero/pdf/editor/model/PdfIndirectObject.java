package net.hero.pdf.editor.model;

/**
 * PDFの間接オブジェクトを表します。
 */
public record PdfIndirectObject(int objectId, int generationId, PdfObject object) implements PdfObject {
    @Override
    public String toString() {
        return objectId + " " + generationId + " obj\n" + object.toString() + "\nendobj";
    }
}
