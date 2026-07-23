package com.careerpulse.careerpulse_backend.util;

import com.careerpulse.careerpulse_backend.entity.Resume;

import java.io.InputStream;

/**
 * Extracts raw plain text from a resume file. One implementation per
 * supported {@link Resume.FileType}.
 */
public interface ResumeTextExtractor {

    Resume.FileType supports();

    String extractText(InputStream inputStream);
}
