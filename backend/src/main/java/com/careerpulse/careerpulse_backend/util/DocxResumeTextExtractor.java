package com.careerpulse.careerpulse_backend.util;

import com.careerpulse.careerpulse_backend.entity.Resume;
import com.careerpulse.careerpulse_backend.exception.ResumeParsingException;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;

/**
 * Extracts plain text from DOCX resumes using Apache POI.
 *
 * The Phase 6 spec calls out PDFBox for PDF specifically; this extractor
 * fills the equivalent gap for DOCX so parsing works for both formats
 * accepted by the upload module (Phase 5), rather than silently failing
 * on half of the resumes users can upload.
 */
@Component
public class DocxResumeTextExtractor implements ResumeTextExtractor {

    @Override
    public Resume.FileType supports() {
        return Resume.FileType.DOCX;
    }

    @Override
    public String extractText(InputStream inputStream) {
        try (XWPFDocument document = new XWPFDocument(inputStream);
             XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return extractor.getText();
        } catch (IOException ex) {
            throw new ResumeParsingException("Failed to extract text from DOCX resume", ex);
        }
    }
}
