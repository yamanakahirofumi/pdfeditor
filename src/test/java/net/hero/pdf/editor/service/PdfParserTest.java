package net.hero.pdf.editor.service;

import net.hero.pdf.editor.model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class PdfParserTest {

    @TempDir
    Path tempDir;

    @Test
    void testParseSimplePdf() throws IOException {
        String pdfContent = 
            "%PDF-1.7\n" +
            "1 0 obj\n" +
            "<< /Type /Catalog /Pages 2 0 R >>\n" +
            "endobj\n" +
            "2 0 obj\n" +
            "<< /Type /Pages /Count 1 /Kids [3 0 R] >>\n" +
            "endobj\n" +
            "3 0 obj\n" +
            "<< /Type /Page /Parent 2 0 R /Contents (Hello World) >>\n" +
            "endobj\n" +
            "trailer\n" +
            "<< /Root 1 0 R /Size 3 >>\n" +
            "startxref\n" +
            "123\n" +
            "%%EOF";
        
        Path pdfFile = tempDir.resolve("test.pdf");
        Files.writeString(pdfFile, pdfContent);

        PdfParser parser = new PdfParser();
        PdfDocument doc = parser.parse(pdfFile);

        assertEquals("1.7", doc.getVersion());
        assertEquals(3, doc.getObjects().size());
        assertEquals(1, doc.getPages().size());
        
        PdfPage page1 = doc.getPages().get(0);
        assertEquals(1, page1.pageNumber());
        assertEquals(3, page1.pageReference().objectId());
        assertEquals("/Page", page1.pageDictionary().get("Type").toString());

        PdfIndirectObject obj1 = doc.getObject(1);
        assertNotNull(obj1);
        assertTrue(obj1.object() instanceof PdfDictionary);
        PdfDictionary dict1 = (PdfDictionary) obj1.object();
        assertEquals("/Catalog", dict1.get("Type").toString());

        PdfDictionary trailer = doc.getTrailer();
        assertEquals("1 0 R", trailer.get("Root").toString());
    }

    @Test
    void testParseMalformedPdf() throws IOException {
        // 一部が壊れているPDF
        String pdfContent = 
            "%PDF-1.7\n" +
            "1 0 obj\n" +
            "<< /Type /Catalog /Pages 2 0 R >>\n" +
            "endobj\n" +
            "2 0 obj\n" +
            "Malformed Data Here\n" +
            "endobj\n" +
            "3 0 obj\n" +
            "<< /Type /Page >>\n" +
            "endobj\n" +
            "trailer\n" +
            "<< /Root 1 0 R >>\n" +
            "%%EOF";
            
        Path pdfFile = tempDir.resolve("malformed.pdf");
        Files.writeString(pdfFile, pdfContent);

        PdfParser parser = new PdfParser();
        PdfDocument doc = parser.parse(pdfFile);

        // 1と3は読み込めているはず
        assertNotNull(doc.getObject(1));
        assertNotNull(doc.getObject(3));
        
        // 2はMalformedになっているか、スキップされている
        PdfIndirectObject obj2 = doc.getObject(2);
        if (obj2 != null) {
            assertTrue(obj2.object() instanceof PdfMalformedObject || obj2.object() instanceof PdfNull);
        }
    }

    @Test
    void testParseHierarchicalPages() throws IOException {
        String pdfContent = 
            "%PDF-1.7\n" +
            "1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj\n" +
            "2 0 obj << /Type /Pages /Count 2 /Kids [3 0 R 4 0 R] >> endobj\n" +
            "3 0 obj << /Type /Pages /Count 1 /Parent 2 0 R /Kids [5 0 R] >> endobj\n" +
            "4 0 obj << /Type /Page /Parent 2 0 R /Contents (Page 2) >> endobj\n" +
            "5 0 obj << /Type /Page /Parent 3 0 R /Contents (Page 1) >> endobj\n" +
            "trailer << /Root 1 0 R >>\n" +
            "%%EOF";
            
        Path pdfFile = tempDir.resolve("hierarchical.pdf");
        Files.writeString(pdfFile, pdfContent);

        PdfParser parser = new PdfParser();
        PdfDocument doc = parser.parse(pdfFile);

        assertEquals(2, doc.getPages().size());
        assertEquals(5, pageRef(doc.getPages().get(0)));
        assertEquals(4, pageRef(doc.getPages().get(1)));
    }

    private int pageRef(PdfPage page) {
        return page.pageReference().objectId();
    }
}
