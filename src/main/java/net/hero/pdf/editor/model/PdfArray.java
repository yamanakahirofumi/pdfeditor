package net.hero.pdf.editor.model;

import java.util.List;
import java.util.stream.Collectors;

/**
 * PDFの配列オブジェクトを表します。
 */
public record PdfArray(List<PdfObject> elements) implements PdfObject {
    @Override
    public String toString() {
        return "[" + elements.stream().map(Object::toString).collect(Collectors.joining(" ")) + "]";
    }
}
