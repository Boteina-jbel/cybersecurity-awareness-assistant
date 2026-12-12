package com.project.cyberassistant.document.processor;

import com.project.cyberassistant.common.exception.InvalidFileUploadException;
import com.project.cyberassistant.config.IngestionProperties;
import com.project.cyberassistant.document.entity.DocumentFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;

@Component
public class FileUploadValidator {

    private static final Map<String, DocumentFormat> ALLOWED_EXTENSIONS = Map.of(
            ".pdf", DocumentFormat.PDF,
            ".html", DocumentFormat.HTML,
            ".htm", DocumentFormat.HTML,
            ".md", DocumentFormat.MARKDOWN,
            ".txt", DocumentFormat.TXT,
            ".json", DocumentFormat.JSON,
            ".csv", DocumentFormat.CSV
    );

    private static final Set<String> ALLOWED_MIME_PREFIXES = Set.of(
            "application/pdf",
            "text/html",
            "text/markdown",
            "text/plain",
            "application/json",
            "text/csv",
            "application/csv",
            "application/octet-stream"
    );

    private final IngestionProperties properties;

    public FileUploadValidator(IngestionProperties properties) {
        this.properties = properties;
    }

    public DocumentFormat validateAndDetectFormat(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileUploadException(HttpStatus.BAD_REQUEST, "Uploaded file must not be empty");
        }
        if (file.getSize() > properties.maxUploadSizeBytes()) {
            throw new InvalidFileUploadException(HttpStatus.PAYLOAD_TOO_LARGE, "File exceeds maximum allowed size of 15 MB");
        }

        String originalName = file.getOriginalFilename();
        if (originalName == null || originalName.isBlank() || originalName.contains("..") || originalName.contains("/") || originalName.contains("\\")) {
            throw new InvalidFileUploadException(HttpStatus.BAD_REQUEST, "Invalid or unsafe filename");
        }

        int dotIdx = originalName.lastIndexOf('.');
        if (dotIdx < 0) {
            throw new InvalidFileUploadException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "File must have a supported extension (.pdf, .html, .md, .txt, .json, .csv)");
        }
        String ext = originalName.substring(dotIdx).toLowerCase();
        DocumentFormat format = ALLOWED_EXTENSIONS.get(ext);
        if (format == null) {
            throw new InvalidFileUploadException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported file extension: " + ext);
        }

        String contentType = file.getContentType();
        if (contentType != null) {
            String baseType = contentType.split(";")[0].trim().toLowerCase();
            if (!ALLOWED_MIME_PREFIXES.contains(baseType)) {
                throw new InvalidFileUploadException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported MIME type: " + baseType);
            }
        }

        validateMagicBytes(file, format);
        return format;
    }

    private void validateMagicBytes(MultipartFile file, DocumentFormat format) {
        try {
            byte[] header = file.getInputStream().readNBytes(16);
            if (header.length == 0) {
                throw new InvalidFileUploadException(HttpStatus.BAD_REQUEST, "Uploaded file has no readable bytes");
            }
            if (format == DocumentFormat.PDF) {
                String magic = new String(header, 0, Math.min(5, header.length), StandardCharsets.US_ASCII);
                if (!"%PDF-".equals(magic)) {
                    throw new InvalidFileUploadException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "File does not contain a valid PDF header (%PDF-)");
                }
            }
        } catch (IOException e) {
            throw new InvalidFileUploadException(HttpStatus.BAD_REQUEST, "Unable to read uploaded file content");
        }
    }
}
