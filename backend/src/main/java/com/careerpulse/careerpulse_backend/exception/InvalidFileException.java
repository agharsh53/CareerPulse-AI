package com.careerpulse.careerpulse_backend.exception;

/**
 * Thrown when an uploaded file fails format or size validation
 * (wrong extension/content-type, empty file, exceeds the configured
 * max size, etc.).
 */
public class InvalidFileException extends RuntimeException {
    public InvalidFileException(String message) {
        super(message);
    }
}
