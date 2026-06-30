package net.hero.pdf.editor.model;

/**
 * PDFの各ページを表すクラスです。
 */
public record PdfPage(int pageNumber, PdfIndirectReference pageReference, PdfDictionary pageDictionary) {
}
