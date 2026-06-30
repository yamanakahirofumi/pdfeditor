package net.hero.pdf.editor.model;

import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * PDFドキュメント全体を表す集約ルートです。
 */
public final class PdfDocument {
    private final Path filePath;
    private final String version;
    private final Map<Integer, PdfIndirectObject> objects;
    private final PdfDictionary trailer;
    private final List<PdfPage> pages;

    public PdfDocument(Path filePath, String version, Map<Integer, PdfIndirectObject> objects, PdfDictionary trailer, List<PdfPage> pages) {
        this.filePath = filePath;
        this.version = version;
        this.objects = Collections.unmodifiableMap(new TreeMap<>(objects));
        this.trailer = trailer;
        this.pages = List.copyOf(pages);
    }

    public Path getFilePath() {
        return filePath;
    }

    public String getVersion() {
        return version;
    }

    public Map<Integer, PdfIndirectObject> getObjects() {
        return objects;
    }

    public PdfDictionary getTrailer() {
        return trailer;
    }

    public List<PdfPage> getPages() {
        return pages;
    }

    public PdfIndirectObject getObject(int objectId) {
        return objects.get(objectId);
    }

    public PdfDictionary getCatalog() {
        PdfObject root = trailer.get("Root");
        if (root instanceof PdfIndirectReference ref) {
            PdfIndirectObject obj = getObject(ref.objectId());
            if (obj != null && obj.object() instanceof PdfDictionary dict) {
                return dict;
            }
        } else if (root instanceof PdfDictionary dict) {
            return dict;
        }
        return null;
    }
}
