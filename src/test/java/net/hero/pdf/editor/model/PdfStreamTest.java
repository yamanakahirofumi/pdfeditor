package net.hero.pdf.editor.model;

import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.zip.Deflater;
import java.io.ByteArrayOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class PdfStreamTest {

    @Test
    void testGetDecompressedDataFlate() throws Exception {
        String originalText = "Hello FlateDecode Content Stream";
        byte[] compressed = compressFlate(originalText.getBytes(StandardCharsets.UTF_8));

        PdfDictionary dict = new PdfDictionary(Map.of(
            new PdfName("Filter"), new PdfName("FlateDecode"),
            new PdfName("Length"), new PdfNumeric(compressed.length)
        ));

        PdfStream stream = new PdfStream(dict, compressed);
        byte[] decompressed = stream.getDecompressedData();

        assertEquals(originalText, new String(decompressed, StandardCharsets.UTF_8));
    }

    @Test
    void testGetDecompressedDataNoFilter() {
        String originalText = "Plain Text Content";
        byte[] data = originalText.getBytes(StandardCharsets.UTF_8);

        PdfDictionary dict = new PdfDictionary(Map.of(
            new PdfName("Length"), new PdfNumeric(data.length)
        ));

        PdfStream stream = new PdfStream(dict, data);
        byte[] decompressed = stream.getDecompressedData();

        assertArrayEquals(data, decompressed);
    }

    private byte[] compressFlate(byte[] data) throws Exception {
        Deflater deflater = new Deflater();
        deflater.setInput(data);
        deflater.finish();
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream(data.length);
        byte[] buffer = new byte[1024];
        while (!deflater.finished()) {
            int count = deflater.deflate(buffer);
            outputStream.write(buffer, 0, count);
        }
        deflater.end();
        return outputStream.toByteArray();
    }
}
