package com.careerpulse.careerpulse_backend.service;

import com.careerpulse.careerpulse_backend.dto.response.ResumeResponse;
import com.careerpulse.careerpulse_backend.entity.User;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ResumeService {

    ResumeResponse upload(MultipartFile file, User owner);

    List<ResumeResponse> listForUser(User owner);

    ResumeResponse getForUser(Long resumeId, User owner);

    void deleteForUser(Long resumeId, User owner);
}
