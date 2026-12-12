package com.project.cyberassistant.common.exception;

import org.springframework.http.HttpStatus;

public class InvalidFileUploadException extends AppException {
    public InvalidFileUploadException(HttpStatus status, String message) {
        super(status, "INVALID_FILE_UPLOAD", message);
    }
}
