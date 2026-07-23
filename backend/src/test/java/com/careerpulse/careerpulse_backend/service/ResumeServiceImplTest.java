package com.careerpulse.careerpulse_backend.service;

import com.careerpulse.careerpulse_backend.dto.response.ResumeResponse;
import com.careerpulse.careerpulse_backend.entity.Resume;
import com.careerpulse.careerpulse_backend.entity.User;
import com.careerpulse.careerpulse_backend.exception.InvalidFileException;
import com.careerpulse.careerpulse_backend.exception.ResumeNotFoundException;
import com.careerpulse.careerpulse_backend.repository.ResumeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResumeServiceImplTest {

    @Mock
    private ResumeRepository resumeRepository;

    private ResumeServiceImpl resumeService;
    private User owner;

    @BeforeEach
    void setUp(@TempDir Path tempDir) {
        // Real ResumeServiceImpl instance (not @InjectMocks) — its
        // constructor takes plain values rather than only Spring beans,
        // so it's just as easy to build directly with test-sized limits
        // (1 KB max) as it would be to wire it through Spring.
        resumeService = new ResumeServiceImpl(
                resumeRepository,
                tempDir.toString(),
                1L, // max-size-kb: deliberately tiny so oversized-file tests don't need huge fixtures
                "pdf,docx");
        owner = User.builder().id(42L).name("Ada Lovelace").email("ada@example.com").build();
    }

    @Test
    void upload_savesResumeWithCorrectMetadata() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "my-resume.pdf", "application/pdf", "small pdf content".getBytes(StandardCharsets.UTF_8));

        when(resumeRepository.save(any(Resume.class))).thenAnswer(inv -> {
            Resume r = inv.getArgument(0);
            r.setId(1L);
            return r;
        });

        ResumeResponse response = resumeService.upload(file, owner);

        assertThat(response.getFileName()).isEqualTo("my-resume.pdf");
        assertThat(response.getFileType()).isEqualTo("PDF");
        assertThat(response.getFileSizeKb()).isGreaterThan(0);

        verify(resumeRepository).save(argThat(r ->
                r.getUser() == owner && Files.exists(Path.of(r.getStoragePath()))));
    }

    @Test
    void upload_rejectsDisallowedExtension() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "resume.txt", "text/plain", "hello".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> resumeService.upload(file, owner))
                .isInstanceOf(InvalidFileException.class);

        verify(resumeRepository, never()).save(any());
    }

    @Test
    void upload_rejectsOversizedFile() {
        byte[] tooBig = new byte[2 * 1024]; // 2 KB, over the 1 KB test limit
        MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", tooBig);

        assertThatThrownBy(() -> resumeService.upload(file, owner))
                .isInstanceOf(InvalidFileException.class)
                .hasMessageContaining("exceeds");
    }

    @Test
    void upload_rejectsContentTypeExtensionMismatch() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "resume.pdf", "image/png", "not really a pdf".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> resumeService.upload(file, owner))
                .isInstanceOf(InvalidFileException.class);
    }

    @Test
    void upload_rejectsEmptyFile() {
        MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", new byte[0]);

        assertThatThrownBy(() -> resumeService.upload(file, owner))
                .isInstanceOf(InvalidFileException.class);
    }

    @Test
    void deleteForUser_removesFileFromDiskAndRow(@TempDir Path tempDir) throws Exception {
        Path storedFile = tempDir.resolve("some-uuid.pdf");
        Files.writeString(storedFile, "content");

        Resume resume = Resume.builder()
                .id(5L)
                .user(owner)
                .fileName("resume.pdf")
                .storagePath(storedFile.toString())
                .build();

        when(resumeRepository.findByIdAndUserId(5L, owner.getId())).thenReturn(Optional.of(resume));

        resumeService.deleteForUser(5L, owner);

        assertThat(Files.exists(storedFile)).isFalse();
        verify(resumeRepository).delete(resume);
    }

    @Test
    void deleteForUser_throwsWhenResumeBelongsToSomeoneElseOrDoesNotExist() {
        when(resumeRepository.findByIdAndUserId(99L, owner.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> resumeService.deleteForUser(99L, owner))
                .isInstanceOf(ResumeNotFoundException.class);

        verify(resumeRepository, never()).delete(any());
    }

    @Test
    void getForUser_throwsWhenNotOwned() {
        when(resumeRepository.findByIdAndUserId(7L, owner.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> resumeService.getForUser(7L, owner))
                .isInstanceOf(ResumeNotFoundException.class);
    }

    @Test
    void listForUser_mapsEntitiesToResponses() {
        Resume resume = Resume.builder()
                .id(1L)
                .user(owner)
                .fileName("resume.pdf")
                .fileType(Resume.FileType.PDF)
                .fileSizeKb(120)
                .build();
        when(resumeRepository.findByUserIdOrderByUploadedAtDesc(owner.getId())).thenReturn(List.of(resume));

        List<ResumeResponse> responses = resumeService.listForUser(owner);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getFileName()).isEqualTo("resume.pdf");
    }
}
