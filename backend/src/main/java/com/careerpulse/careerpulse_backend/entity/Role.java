package com.careerpulse.careerpulse_backend.entity;

/**
 * Application roles. Stored as a MySQL ENUM('USER','ADMIN') per the
 * Phase 2 schema (users.role).
 */
public enum Role {
    USER,
    ADMIN
}
