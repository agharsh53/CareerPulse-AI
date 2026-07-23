package com.careerpulse.careerpulse_backend.util;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.awt.*;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Low-level PDF drawing helper built directly on PDFBox (no separate PDF
 * library — PDFBox is already a dependency from Phase 6's resume
 * parsing, and its licensing is unambiguous, unlike some alternatives
 * such as iText which are AGPL/commercial dual-licensed).
 *
 * PDFBox has no built-in text wrapping, flowing layout, or charting —
 * all of that is hand-rolled here: word-wrap by measuring glyph widths,
 * manual page-break detection via a Y cursor, and a simple horizontal
 * bar in place of a full charting library (which would be a heavy
 * dependency for one supplementary feature).
 */
public class PdfReportGenerator implements AutoCloseable {

    private static final float MARGIN = 50;
    private static final float PAGE_WIDTH = PDRectangle.A4.getWidth();
    private static final float PAGE_HEIGHT = PDRectangle.A4.getHeight();
    private static final float CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN;

    private static final PDFont FONT_BOLD = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    private static final PDFont FONT_REGULAR = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

    private final PDDocument document;
    private PDPageContentStream contentStream;
    private float cursorY;

    public PdfReportGenerator() throws IOException {
        this.document = new PDDocument();
        newPage();
    }

    private void newPage() throws IOException {
        if (contentStream != null) {
            contentStream.close();
        }
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);
        contentStream = new PDPageContentStream(document, page);
        cursorY = PAGE_HEIGHT - MARGIN;
    }

    private void ensureSpace(float neededHeight) throws IOException {
        if (cursorY - neededHeight < MARGIN) {
            newPage();
        }
    }

    public void drawTitle(String text) throws IOException {
        ensureSpace(30);
        writeLine(text, FONT_BOLD, 20, new Color(0x0F, 0x17, 0x2A));
        cursorY -= 6;
    }

    public void drawSubtitle(String text) throws IOException {
        ensureSpace(18);
        writeLine(text, FONT_REGULAR, 11, new Color(0x64, 0x74, 0x8B));
        cursorY -= 14;
    }

    public void drawSectionHeader(String text) throws IOException {
        ensureSpace(28);
        cursorY -= 6;
        writeLine(text, FONT_BOLD, 14, new Color(0x0E, 0xA5, 0xA4));
        cursorY -= 4;
    }

    public void drawKeyValue(String key, String value) throws IOException {
        ensureSpace(16);
        contentStream.beginText();
        contentStream.setFont(FONT_BOLD, 10);
        contentStream.setNonStrokingColor(new Color(0x0F, 0x17, 0x2A));
        contentStream.newLineAtOffset(MARGIN, cursorY);
        contentStream.showText(key + ": ");
        contentStream.endText();

        float keyWidth = FONT_BOLD.getStringWidth(key + ": ") / 1000f * 10f;
        contentStream.beginText();
        contentStream.setFont(FONT_REGULAR, 10);
        contentStream.setNonStrokingColor(new Color(0x33, 0x33, 0x33));
        contentStream.newLineAtOffset(MARGIN + keyWidth, cursorY);
        contentStream.showText(value == null ? "-" : value);
        contentStream.endText();

        cursorY -= 16;
    }

    public void drawParagraph(String text) throws IOException {
        for (String line : wrapText(text, FONT_REGULAR, 10, CONTENT_WIDTH)) {
            ensureSpace(14);
            writeLine(line, FONT_REGULAR, 10, new Color(0x33, 0x33, 0x33));
        }
        cursorY -= 6;
    }

    public void drawBulletList(List<String> items) throws IOException {
        if (items == null || items.isEmpty()) {
            drawParagraph("None reported.");
            return;
        }
        for (String item : items) {
            List<String> wrapped = wrapText(item, FONT_REGULAR, 10, CONTENT_WIDTH - 14);
            for (int i = 0; i < wrapped.size(); i++) {
                ensureSpace(14);
                String prefix = i == 0 ? "\u2022  " : "   ";
                writeLine(prefix + wrapped.get(i), FONT_REGULAR, 10, new Color(0x33, 0x33, 0x33));
            }
        }
        cursorY -= 6;
    }

    /**
     * Simple horizontal bar in place of a full chart — a filled rectangle
     * proportional to the score, with a light-gray track behind it. Same
     * color thresholds as the frontend's ScoreGauge (Phase 15).
     */
    public void drawScoreBar(String label, int score, Color color) throws IOException {
        ensureSpace(36);

        writeLine(label + "  —  " + score + " / 100", FONT_BOLD, 11, new Color(0x0F, 0x17, 0x2A));
        cursorY -= 4;

        float barHeight = 12;
        float barWidth = CONTENT_WIDTH;
        float filledWidth = barWidth * (Math.max(0, Math.min(100, score)) / 100f);

        contentStream.setNonStrokingColor(new Color(0xE2, 0xE8, 0xF0));
        contentStream.addRect(MARGIN, cursorY - barHeight, barWidth, barHeight);
        contentStream.fill();

        contentStream.setNonStrokingColor(color);
        contentStream.addRect(MARGIN, cursorY - barHeight, filledWidth, barHeight);
        contentStream.fill();

        cursorY -= (barHeight + 14);
    }

    private void writeLine(String text, PDFont font, float fontSize, Color color) throws IOException {
        contentStream.beginText();
        contentStream.setFont(font, fontSize);
        contentStream.setNonStrokingColor(color);
        contentStream.newLineAtOffset(MARGIN, cursorY);
        contentStream.showText(text);
        contentStream.endText();
        cursorY -= (fontSize + 4);
    }

    private List<String> wrapText(String text, PDFont font, float fontSize, float maxWidth) throws IOException {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return lines;
        }
        String[] words = text.split("\\s+");
        StringBuilder current = new StringBuilder();

        for (String word : words) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            float width = font.getStringWidth(candidate) / 1000f * fontSize;
            if (width > maxWidth && !current.isEmpty()) {
                lines.add(current.toString());
                current = new StringBuilder(word);
            } else {
                current = new StringBuilder(candidate);
            }
        }
        if (!current.isEmpty()) {
            lines.add(current.toString());
        }
        return lines;
    }

    public byte[] finish() throws IOException {
        contentStream.close();
        contentStream = null;
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        document.save(out);
        return out.toByteArray();
    }

    @Override
    public void close() throws IOException {
        document.close();
    }
}
