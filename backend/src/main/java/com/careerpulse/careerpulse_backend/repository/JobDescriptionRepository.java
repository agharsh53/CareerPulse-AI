package com.careerpulse.careerpulse_backend.repository;

import com.careerpulse.careerpulse_backend.entity.JobDescription;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobDescriptionRepository extends JpaRepository<JobDescription, Long> {
}
