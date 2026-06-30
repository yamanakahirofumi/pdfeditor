package net.hero.pdf.editor.model;

import java.io.ByteArrayOutputStream;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * PDFのストリームオブジェクトを表します。
 */
public record PdfStream(PdfDictionary dictionary, byte[] data) implements PdfObject {
    @Override
    public String toString() {
        return dictionary.toString() + " stream ... endstream";
    }

    /**
     * ストリームデータを復号（解凍）して返します。
     * 現在は FlateDecode のみに対応しています。
     */
    public byte[] getDecompressedData() {
        PdfObject filter = dictionary.get("Filter");
        if (filter == null) {
            return data;
        }

        if (filter instanceof PdfName name && name.toString().equals("/FlateDecode")) {
            return decompressFlate(data);
        } else if (filter instanceof PdfArray array) {
            // 簡易的に、配列の最後に FlateDecode がある場合のみ対応
            PdfObject lastFilter = array.elements().get(array.elements().size() - 1);
            if (lastFilter instanceof PdfName name && name.toString().equals("/FlateDecode")) {
                return decompressFlate(data);
            }
        }

        return data;
    }

    private byte[] decompressFlate(byte[] compressedData) {
        Inflater inflater = new Inflater();
        inflater.setInput(compressedData);
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream(compressedData.length);
        byte[] buffer = new byte[4096];
        try {
            while (!inflater.finished()) {
                int count = inflater.inflate(buffer);
                if (count == 0) {
                    if (inflater.needsInput()) break;
                    if (inflater.needsDictionary()) break;
                }
                outputStream.write(buffer, 0, count);
            }
            return outputStream.toByteArray();
        } catch (DataFormatException e) {
            System.err.println("Decompression failed: " + e.getMessage());
            return compressedData;
        } finally {
            inflater.end();
        }
    }
}
