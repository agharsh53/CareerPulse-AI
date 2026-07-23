package com.careerpulse.careerpulse_backend.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParsedResumeResponse {

    private Long resumeId;
    private String name;
    private String email;
    private String phone;
    private String education;
    private List<String> skills;
    private String projects;
    private String experience;
    private String certifications;
    private Integer rawTextLength;
}
