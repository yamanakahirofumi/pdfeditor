package net.hero.pdf.editor.model;

import java.util.Map;
import java.util.stream.Collectors;

/**
 * PDFの辞書オブジェクトを表します。
 */
public record PdfDictionary(Map<PdfName, PdfObject> entries) implements PdfObject {
    @Override
    public String toString() {
        return "<< " + entries.entrySet().stream()
                .map(e -> e.getKey().toString() + " " + e.getValue().toString())
                .collect(Collectors.joining(" ")) + " >>";
    }

    public PdfObject get(String key) {
        return entries.get(new PdfName(key));
    }
}
