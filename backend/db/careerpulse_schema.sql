-- =========================================================
-- CareerPulse AI — Database Schema
-- MySQL 8.x / InnoDB / utf8mb4
-- Phase 2: Database Design
-- =========================================================

-- CREATE DATABASE IF NOT EXISTS careerpulse_ai
--   CHARACTER SET utf8mb4
--   COLLATE utf8mb4_unicode_ci;

-- USE careerpulse_ai;

-- ---------------------------------------------------------
-- Table: users
-- ---------------------------------------------------------
CREATE TABLE users (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(100)        NOT NULL,
    email           VARCHAR(150)        NOT NULL,
    password_hash   VARCHAR(255)        NOT NULL,
    role            ENUM('USER','ADMIN') NOT NULL DEFAULT 'USER',
    is_active       BOOLEAN             NOT NULL DEFAULT TRUE,
    refresh_token   VARCHAR(512)        NULL,
    created_at      TIMESTAMP           NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP           NOT NULL DEFAULT CURRENT_TIMESTAMP
                                          ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_users_email UNIQUE (email)
) ENGINE=InnoDB;

-- ---------------------------------------------------------
-- Table: job_descriptions
-- (created before resume_analyses since it's referenced there)
-- ---------------------------------------------------------
CREATE TABLE job_descriptions (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id           BIGINT              NOT NULL,
    job_title         VARCHAR(200)        NULL,
    description_text  LONGTEXT            NOT NULL,
    created_at        TIMESTAMP           NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_jobdesc_user
        FOREIGN KEY (user_id) REFERENCES users(id)
        ON DELETE CASCADE,
    INDEX idx_jobdesc_user (user_id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------
-- Table: resumes
-- ---------------------------------------------------------
CREATE TABLE resumes (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id        BIGINT              NOT NULL,
    file_name      VARCHAR(255)        NOT NULL,
    file_type      ENUM('PDF','DOCX')  NOT NULL,
    file_size_kb   INT                 NOT NULL,
    storage_path   VARCHAR(500)        NOT NULL,
    parsed_text    LONGTEXT            NULL,
    uploaded_at    TIMESTAMP           NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_resumes_user
        FOREIGN KEY (user_id) REFERENCES users(id)
        ON DELETE CASCADE,
    INDEX idx_resumes_user (user_id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------
-- Table: resume_analyses
-- ---------------------------------------------------------
CREATE TABLE resume_analyses (
    id                          BIGINT AUTO_INCREMENT PRIMARY KEY,
    resume_id                   BIGINT         NOT NULL,
    job_description_id          BIGINT         NULL,
    ats_score                   INT            NOT NULL,
    strengths                   TEXT           NULL,
    weaknesses                  TEXT           NULL,
    missing_skills               TEXT          NULL,
    grammar_suggestions          TEXT          NULL,
    formatting_suggestions       TEXT          NULL,
    project_suggestions          TEXT          NULL,
    career_suggestions           TEXT          NULL,
    skill_match_percent          DECIMAL(5,2)  NULL,
    keyword_match_percent        DECIMAL(5,2)  NULL,
    experience_match_percent     DECIMAL(5,2)  NULL,
    interview_probability        DECIMAL(5,2)  NULL,
    analyzed_at                  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_analysis_resume
        FOREIGN KEY (resume_id) REFERENCES resumes(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_analysis_jobdesc
        FOREIGN KEY (job_description_id) REFERENCES job_descriptions(id)
        ON DELETE SET NULL,
    CONSTRAINT chk_ats_score CHECK (ats_score BETWEEN 0 AND 100),
    INDEX idx_analysis_resume (resume_id),
    INDEX idx_analysis_jobdesc (job_description_id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------
-- Table: analysis_history
-- ---------------------------------------------------------
CREATE TABLE analysis_history (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id       BIGINT         NOT NULL,
    analysis_id   BIGINT         NOT NULL,
    resume_name   VARCHAR(255)   NOT NULL,
    ats_score     INT            NOT NULL,
    created_at    TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_history_user
        FOREIGN KEY (user_id) REFERENCES users(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_history_analysis
        FOREIGN KEY (analysis_id) REFERENCES resume_analyses(id)
        ON DELETE CASCADE,
    CONSTRAINT uq_history_analysis UNIQUE (analysis_id),
    INDEX idx_history_user (user_id),
    INDEX idx_history_created_at (created_at)
) ENGINE=InnoDB;

-- =========================================================
-- End of schema
-- =========================================================
