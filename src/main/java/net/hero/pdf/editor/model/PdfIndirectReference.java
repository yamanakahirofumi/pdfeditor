package net.hero.pdf.editor.model;

/**
 * PDFの間接参照を表します。 (例: 3 0 R)
 */
public record PdfIndirectReference(int objectId, int generationId) implements PdfObject {
    @Override
    public String toString() {
        return objectId + " " + generationId + " R";
    }
}
