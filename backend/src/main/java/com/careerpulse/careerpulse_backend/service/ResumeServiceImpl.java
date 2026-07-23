package com.careerpulse.careerpulse_backend.service;

import com.careerpulse.careerpulse_backend.dto.response.ResumeResponse;
import com.careerpulse.careerpulse_backend.entity.Resume;
import com.careerpulse.careerpulse_backend.entity.User;
import com.careerpulse.careerpulse_backend.exception.FileStorageException;
import com.careerpulse.careerpulse_backend.exception.InvalidFileException;
import com.careerpulse.careerpulse_backend.exception.ResumeNotFoundException;
import com.careerpulse.careerpulse_backend.repository.ResumeRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Slf4j
public class ResumeServiceImpl implements ResumeService {

    private final ResumeRepository resumeRepository;
    private final Path storageRoot;
    private final long maxSizeBytes;
    private final Set<String> allowedExtensions;

    public ResumeServiceImpl(
            ResumeRepository resumeRepository,
            @Value("${app.resume.storage-path}") String storagePath,
            @Value("${app.resume.max-size-kb}") long maxSizeKb,
            @Value("${app.resume.allowed-extensions}") String allowedExtensionsCsv) {
        this.resumeRepository = resumeRepository;
        this.storageRoot = Paths.get(storagePath).toAbsolutePath().normalize();
        this.maxSizeBytes = maxSizeKb * 1024L;
        this.allowedExtensions = Set.of(allowedExtensionsCsv.toLowerCase().split("\\s*,\\s*"));

        try {
            Files.createDirectories(this.storageRoot);
        } catch (IOException ex) {
            throw new FileStorageException("Could not initialize resume storage directory", ex);
        }
    }

    @Override
    @Transactional
    public ResumeResponse upload(MultipartFile file, User owner) {
        validate(file);

        String extension = extractExtension(file.getOriginalFilename());
        Resume.FileType fileType = "pdf".equals(extension) ? Resume.FileType.PDF : Resume.FileType.DOCX;

        // Store under a per-user subdirectory with a UUID filename so the
        // original (user-controlled) filename can never be used to
        // traverse the filesystem or collide with another upload.
        Path userDir = storageRoot.resolve(String.valueOf(owner.getId()));
        String storedFileName = UUID.randomUUID() + "." + extension;
        Path targetPath = userDir.resolve(storedFileName);

        try {
            Files.createDirectories(userDir);
            file.transferTo(targetPath);
        } catch (IOException ex) {
            throw new FileStorageException("Failed to store uploaded file", ex);
        }

        Resume resume = Resume.builder()
                .user(owner)
                .fileName(sanitizeDisplayName(file.getOriginalFilename()))
                .fileType(fileType)
                .fileSizeKb((int) Math.ceil(file.getSize() / 1024.0))
                .storagePath(targetPath.toString())
                .build();

        resume = resumeRepository.save(resume);
        log.info("Resume {} uploaded for user {}", resume.getId(), owner.getId());

        return toResponse(resume);
    }

    @Override
    public List<ResumeResponse> listForUser(User owner) {
        return resumeRepository.findByUserIdOrderByUploadedAtDesc(owner.getId())
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    public ResumeResponse getForUser(Long resumeId, User owner) {
        return toResponse(findOwned(resumeId, owner));
    }

    @Override
    @Transactional
    public void deleteForUser(Long resumeId, User owner) {
        Resume resume = findOwned(resumeId, owner);

        try {
            Files.deleteIfExists(Paths.get(resume.getStoragePath()));
        } catch (IOException ex) {
            throw new FileStorageException("Failed to delete resume file from storage", ex);
        }

        resumeRepository.delete(resume);
        log.info("Resume {} deleted for user {}", resumeId, owner.getId());
    }

    private Resume findOwned(Long resumeId, User owner) {
        return resumeRepository.findByIdAndUserId(resumeId, owner.getId())
                .orElseThrow(() -> new ResumeNotFoundException(resumeId));
    }

    private void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("Uploaded file is empty");
        }

        if (file.getSize() > maxSizeBytes) {
            throw new InvalidFileException(
                    "File exceeds the maximum allowed size of " + (maxSizeBytes / 1024) + " KB");
        }

        String extension = extractExtension(file.getOriginalFilename());
        if (extension == null || !allowedExtensions.contains(extension)) {
            throw new InvalidFileException("Only these file types are allowed: " + allowedExtensions);
        }

        String contentType = file.getContentType();
        boolean validContentType = "pdf".equals(extension)
                ? "application/pdf".equals(contentType)
                : ("application/vnd.openxmlformats-officedocument.wordprocessingml.document".equals(contentType)
                    || "application/octet-stream".equals(contentType)); // some clients send generic octet-stream for docx

        if (!validContentType) {
            throw new InvalidFileException("File content does not match its extension (" + extension + ")");
        }
    }

    private String extractExtension(String originalFilename) {
        if (originalFilename == null || !originalFilename.contains(".")) {
            return null;
        }
        return originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase();
    }

    private String sanitizeDisplayName(String originalFilename) {
        if (originalFilename == null) {
            return "resume";
        }
        // Strip any path components a malicious client might include;
        // keep only the base filename for display purposes.
        String base = Paths.get(originalFilename).getFileName().toString();
        return base.length() > 255 ? base.substring(0, 255) : base;
    }

    private ResumeResponse toResponse(Resume resume) {
        return ResumeResponse.builder()
                .id(resume.getId())
                .fileName(resume.getFileName())
                .fileType(resume.getFileType().name())
                .fileSizeKb(resume.getFileSizeKb())
                .uploadedAt(resume.getUploadedAt())
                .build();
    }
}
