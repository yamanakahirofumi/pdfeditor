package net.hero.pdf.editor.service;

import net.hero.pdf.editor.model.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * PDFファイルを解析して PdfDocument を生成するクラスです。
 */
public class PdfParser {

    private byte[] data;
    private int pos;

    public PdfDocument parse(Path path) throws IOException {
        this.data = Files.readAllBytes(path);
        this.pos = 0;

        String version = parseHeader();
        int startXref = findStartXref();
        
        // 簡易実装のため、まずはオブジェクトを愚直に探すアプローチも併用する
        Map<Integer, PdfIndirectObject> objects = new HashMap<>();
        try {
            parseObjects(objects);
        } catch (Exception e) {
            // 解析エラーが発生しても、そこまでに読み込めたものを返す
            System.err.println("Error during object parsing: " + e.getMessage());
        }

        PdfDictionary trailer = findTrailer();

        PdfDocument tempDoc = new PdfDocument(path, version, objects, trailer, List.of());
        List<PdfPage> pages = new ArrayList<>();
        try {
            collectPages(tempDoc, pages);
        } catch (Exception e) {
            System.err.println("Error during page collection: " + e.getMessage());
        }

        return new PdfDocument(path, version, objects, trailer, pages);
    }

    private void collectPages(PdfDocument doc, List<PdfPage> pages) {
        PdfDictionary catalog = doc.getCatalog();
        if (catalog == null) return;

        PdfObject pagesRef = catalog.get("Pages");
        if (pagesRef instanceof PdfIndirectReference ref) {
            PdfIndirectObject pagesObj = doc.getObject(ref.objectId());
            if (pagesObj != null && pagesObj.object() instanceof PdfDictionary pagesDict) {
                collectPagesRecursive(doc, pagesDict, pages);
            }
        }
    }

    private void collectPagesRecursive(PdfDocument doc, PdfDictionary pagesDict, List<PdfPage> pages) {
        PdfObject kids = pagesDict.get("Kids");
        if (kids instanceof PdfArray array) {
            for (PdfObject kidRefObj : array.elements()) {
                if (kidRefObj instanceof PdfIndirectReference kidRef) {
                    PdfIndirectObject kidObj = doc.getObject(kidRef.objectId());
                    if (kidObj != null && kidObj.object() instanceof PdfDictionary kidDict) {
                        PdfObject typeObj = kidDict.get("Type");
                        if (typeObj instanceof PdfName type) {
                            if (new PdfName("Page").equals(type)) {
                                pages.add(new PdfPage(pages.size() + 1, kidRef, kidDict));
                            } else if (new PdfName("Pages").equals(type)) {
                                collectPagesRecursive(doc, kidDict, pages);
                            }
                        }
                    }
                }
            }
        }
    }

    private String parseHeader() {
        if (data.length < 5) return "Unknown";
        String header = new String(data, 0, Math.min(data.length, 1024), StandardCharsets.US_ASCII);
        if (header.startsWith("%PDF-")) {
            int end = header.indexOf('\n');
            if (end == -1) end = header.indexOf('\r');
            return end != -1 ? header.substring(5, end).trim() : header.substring(5).trim();
        }
        return "Unknown";
    }

    private int findStartXref() {
        String lastPart = new String(data, Math.max(0, data.length - 1024), Math.min(data.length, 1024), StandardCharsets.US_ASCII);
        int index = lastPart.lastIndexOf("startxref");
        if (index != -1) {
            String sub = lastPart.substring(index + 9).trim();
            StringBuilder sb = new StringBuilder();
            for (char c : sub.toCharArray()) {
                if (Character.isDigit(c)) sb.append(c);
                else break;
            }
            if (sb.length() > 0) return Integer.parseInt(sb.toString());
        }
        return -1;
    }

    private PdfDictionary findTrailer() {
        String lastPart = new String(data, Math.max(0, data.length - 4096), Math.min(data.length, 4096), StandardCharsets.US_ASCII);
        int trailerIdx = lastPart.lastIndexOf("trailer");
        if (trailerIdx != -1) {
            // trailerキーワードの後の辞書をパースする
            int start = lastPart.indexOf("<<", trailerIdx);
            if (start != -1) {
                this.pos = Math.max(0, data.length - 4096) + start;
                PdfObject obj = parseObject();
                if (obj instanceof PdfDictionary dict) return dict;
            }
        }
        return new PdfDictionary(Map.of());
    }

    private void parseObjects(Map<Integer, PdfIndirectObject> objects) {
        // 全体を走査して "n m obj" を探す (非常に簡易的な実装)
        String content = new String(data, StandardCharsets.US_ASCII);
        int searchPos = 0;
        while ((searchPos = content.indexOf(" obj", searchPos)) != -1) {
            int start = searchPos - 1;
            while (start >= 0) {
                char c = content.charAt(start);
                if (c == '\n' || c == '\r') break;
                if (!Character.isDigit(c) && !Character.isWhitespace(c)) break;
                start--;
            }
            start++;
            
            String prefix = content.substring(start, searchPos).trim();
            String[] parts = prefix.split("\\s+");
            if (parts.length >= 2) {
                String idStr = parts[parts.length - 2];
                String genStr = parts[parts.length - 1];
                try {
                    if (idStr.matches("\\d+") && genStr.matches("\\d+")) {
                        int id = Integer.parseInt(idStr);
                        int gen = Integer.parseInt(genStr);
                        this.pos = searchPos + 4;
                        skipWhitespace();
                        PdfObject obj = parseObject();
                        objects.put(id, new PdfIndirectObject(id, gen, obj));
                    }
                } catch (Exception e) {
                    System.err.println("Error parsing indirect object " + idStr + ": " + e.getMessage());
                }
            }
            searchPos += 4;
        }
    }

    private PdfObject parseObject() {
        skipWhitespace();
        if (pos >= data.length) return PdfNull.INSTANCE;

        if (peek() == '<') {
            if (peek(1) == '<') {
                return parseDictionary();
            } else {
                return parseHexString();
            }
        } else if (peek() == '(') {
            return parseLiteralString();
        } else if (peek() == '[') {
            return parseArray();
        } else if (peek() == '/') {
            return parseName();
        } else if (peek() == 't' && match("true")) {
            return PdfBoolean.TRUE;
        } else if (peek() == 'f' && match("false")) {
            return PdfBoolean.FALSE;
        } else if (peek() == 'n' && match("null")) {
            return PdfNull.INSTANCE;
        } else if (Character.isDigit(peek()) || peek() == '-' || peek() == '.') {
            return parseNumericOrReference();
        }

        // 未対応、またはパース不能な場合
        System.err.println("Unknown object type at position " + pos + ": " + (char)peek());
        return new PdfMalformedObject("Unknown object type", "");
    }

    private PdfObject parseDictionary() {
        pos += 2; // skip <<
        Map<PdfName, PdfObject> entries = new LinkedHashMap<>();
        while (true) {
            skipWhitespace();
            if (match(">>")) break;
            if (pos >= data.length) break;

            PdfObject key = parseObject();
            if (!(key instanceof PdfName name)) {
                 // 辞書のキーが名前でない場合は不正。適当な場所までスキップするか諦める
                 System.err.println("Invalid dictionary key at position " + pos + ": " + key);
                 break;
            }
            PdfObject value = parseObject();
            entries.put(name, value);
        }
        
        // Streamのチェック
        skipWhitespace();
        if (match("stream")) {
            // streamデータの開始位置。改行コード(CRLF or LF)をスキップ
            if (peek() == '\r') pos++;
            if (peek() == '\n') pos++;
            
            // 辞書の /Length を取得
            PdfObject lengthObj = entries.get(new PdfName("Length"));
            int length = -1;
            if (lengthObj instanceof PdfNumeric num) {
                length = num.intValue();
            }

            if (length < 0) {
                // Fallback: search for "endstream" keyword
                int endstreamIdx = findBytes(data, "endstream".getBytes(StandardCharsets.US_ASCII), pos);
                if (endstreamIdx != -1) {
                    // Backtrack to skip possible EOL before endstream
                    int dataEnd = endstreamIdx;
                    if (dataEnd > pos && data[dataEnd - 1] == '\n') dataEnd--;
                    if (dataEnd > pos && data[dataEnd - 1] == '\r') dataEnd--;
                    length = dataEnd - pos;
                } else {
                    length = 0;
                }
            }
            
            byte[] streamData = new byte[length];
            System.arraycopy(data, pos, streamData, 0, Math.min(length, data.length - pos));
            pos += length;
            skipWhitespace();
            match("endstream");
            return new PdfStream(new PdfDictionary(entries), streamData);
        }
        
        return new PdfDictionary(entries);
    }

    private PdfObject parseArray() {
        pos++; // skip [
        List<PdfObject> elements = new ArrayList<>();
        while (true) {
            skipWhitespace();
            if (match("]")) break;
            if (pos >= data.length) break;
            elements.add(parseObject());
        }
        return new PdfArray(elements);
    }

    private PdfName parseName() {
        pos++; // skip /
        StringBuilder sb = new StringBuilder();
        while (pos < data.length && !isDelimiter(peek()) && !Character.isWhitespace(peek())) {
            sb.append((char) read());
        }
        return new PdfName(sb.toString());
    }

    private PdfObject parseNumericOrReference() {
        StringBuilder sb = new StringBuilder();
        while (pos < data.length && (Character.isDigit(peek()) || peek() == '-' || peek() == '.')) {
            sb.append((char) read());
        }
        String val = sb.toString();
        
        // 間接参照のチェック (例: n m R)
        if (Character.isWhitespace(peek())) {
            int savedPos = pos;
            skipWhitespace();
            StringBuilder sb2 = new StringBuilder();
            while (pos < data.length && Character.isDigit(peek())) {
                sb2.append((char) read());
            }
            if (sb2.length() > 0) {
                skipWhitespace();
                if (match("R")) {
                    return new PdfIndirectReference(Integer.parseInt(val), Integer.parseInt(sb2.toString()));
                }
            }
            pos = savedPos;
        }
        
        try {
            return new PdfNumeric(Double.parseDouble(val));
        } catch (NumberFormatException e) {
            System.err.println("Invalid numeric value at position " + pos + ": " + val);
            return new PdfMalformedObject("Invalid numeric", val);
        }
    }

    private PdfObject parseLiteralString() {
        pos++; // skip (
        StringBuilder sb = new StringBuilder();
        int balance = 1;
        while (pos < data.length && balance > 0) {
            char c = (char) read();
            if (c == '(') balance++;
            else if (c == ')') balance--;
            
            if (balance > 0) sb.append(c);
        }
        return new PdfString(sb.toString(), false);
    }

    private PdfObject parseHexString() {
        pos++; // skip <
        StringBuilder sb = new StringBuilder();
        while (pos < data.length && peek() != '>') {
            sb.append((char) read());
        }
        if (peek() == '>') pos++;
        return new PdfString(sb.toString(), true);
    }

    private void skipWhitespace() {
        while (pos < data.length && (Character.isWhitespace(data[pos]) || data[pos] == 0)) {
            pos++;
        }
        // コメントもスキップ
        if (pos < data.length && data[pos] == '%') {
            while (pos < data.length && data[pos] != '\r' && data[pos] != '\n') {
                pos++;
            }
            skipWhitespace();
        }
    }

    private byte peek() {
        return pos < data.length ? data[pos] : 0;
    }

    private byte peek(int offset) {
        return pos + offset < data.length ? data[pos + offset] : 0;
    }

    private byte read() {
        return data[pos++];
    }

    private boolean match(String s) {
        if (pos + s.length() > data.length) return false;
        for (int i = 0; i < s.length(); i++) {
            if (data[pos + i] != s.charAt(i)) return false;
        }
        pos += s.length();
        return true;
    }

    private boolean isDelimiter(byte b) {
        return b == '(' || b == ')' || b == '<' || b == '>' || b == '[' || b == ']' || b == '{' || b == '}' || b == '/' || b == '%';
    }

    private int findBytes(byte[] source, byte[] target, int start) {
        for (int i = start; i <= source.length - target.length; i++) {
            boolean match = true;
            for (int j = 0; j < target.length; j++) {
                if (source[i + j] != target[j]) {
                    match = false;
                    break;
                }
            }
            if (match) return i;
        }
        return -1;
    }
}
