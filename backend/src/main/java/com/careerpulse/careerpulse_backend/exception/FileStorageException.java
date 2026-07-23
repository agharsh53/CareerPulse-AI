package com.careerpulse.careerpulse_backend.exception;

/**
 * Thrown when reading/writing a resume file on disk fails for reasons
 * unrelated to user input (disk I/O errors, permission issues, etc.).
 */
public class FileStorageException extends RuntimeException {
    public FileStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
