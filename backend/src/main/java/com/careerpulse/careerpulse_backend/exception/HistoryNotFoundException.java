package com.careerpulse.careerpulse_backend.exception;

public class HistoryNotFoundException extends RuntimeException {
    public HistoryNotFoundException(Long id) {
        super("No history entry found with id: " + id);
    }
}
