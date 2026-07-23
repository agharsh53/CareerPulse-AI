package com.careerpulse.careerpulse_backend.service;

import com.careerpulse.careerpulse_backend.dto.response.ParsedResumeResponse;
import com.careerpulse.careerpulse_backend.entity.Resume;
import com.careerpulse.careerpulse_backend.entity.User;
import com.careerpulse.careerpulse_backend.exception.FileStorageException;
import com.careerpulse.careerpulse_backend.exception.ResumeNotFoundException;
import com.careerpulse.careerpulse_backend.exception.ResumeParsingException;
import com.careerpulse.careerpulse_backend.repository.ResumeRepository;
import com.careerpulse.careerpulse_backend.util.ResumeSectionParser;
import com.careerpulse.careerpulse_backend.util.ResumeTextExtractor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Slf4j
public class ResumeParsingServiceImpl implements ResumeParsingService {

    private final ResumeRepository resumeRepository;
    private final Map<Resume.FileType, ResumeTextExtractor> extractors;

    public ResumeParsingServiceImpl(ResumeRepository resumeRepository, List<ResumeTextExtractor> extractorBeans) {
        this.resumeRepository = resumeRepository;
        this.extractors = extractorBeans.stream()
                .collect(Collectors.toMap(ResumeTextExtractor::supports, e -> e));
    }

    @Override
    @Transactional
    public ParsedResumeResponse parse(Long resumeId, User owner) {
        Resume resume = resumeRepository.findByIdAndUserId(resumeId, owner.getId())
                .orElseThrow(() -> new ResumeNotFoundException(resumeId));

        if (resume.getParsedText() == null || resume.getParsedText().isBlank()) {
            String rawText = extractRawText(resume);
            resume.setParsedText(rawText);
            resumeRepository.save(resume);
            log.info("Extracted {} characters of text from resume {}", rawText.length(), resumeId);
        }

        ParsedResumeResponse response = ResumeSectionParser.parse(resume.getParsedText());
        response.setResumeId(resume.getId());
        return response;
    }

    private String extractRawText(Resume resume) {
        ResumeTextExtractor extractor = extractors.get(resume.getFileType());
        if (extractor == null) {
            throw new ResumeParsingException(
                    "No text extractor registered for file type " + resume.getFileType(), null);
        }

        Path path = Paths.get(resume.getStoragePath());
        try (InputStream inputStream = Files.newInputStream(path)) {
            return extractor.extractText(inputStream);
        } catch (IOException ex) {
            throw new FileStorageException("Failed to read stored resume file for parsing", ex);
        }
    }
}
