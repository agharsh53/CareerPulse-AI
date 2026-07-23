package com.careerpulse.careerpulse_backend.util;

import com.careerpulse.careerpulse_backend.entity.Resume;
import com.careerpulse.careerpulse_backend.exception.ResumeParsingException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;

/**
 * Extracts plain text from PDF resumes using Apache PDFBox, per the
 * Phase 6 requirement.
 */
@Component
public class PdfResumeTextExtractor implements ResumeTextExtractor {

    @Override
    public Resume.FileType supports() {
        return Resume.FileType.PDF;
    }

    @Override
    public String extractText(InputStream inputStream) {
        try (PDDocument document = Loader.loadPDF(inputStream.readAllBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            return stripper.getText(document);
        } catch (IOException ex) {
            throw new ResumeParsingException("Failed to extract text from PDF resume", ex);
        }
    }
}
