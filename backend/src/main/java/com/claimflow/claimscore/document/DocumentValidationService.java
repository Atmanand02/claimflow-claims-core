package com.claimflow.claimscore.document;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class DocumentValidationService {

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "application/pdf"
    );

    public void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File cannot be empty.");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("File size must not exceed 5MB.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_MIME_TYPES.contains(contentType) || !hasValidFileSignature(file)) {
            throw new IllegalArgumentException("Invalid file type. Only JPG, PNG, and PDF files are allowed.");
        }
    }

    private boolean hasValidFileSignature(MultipartFile file) {
        try (InputStream is = file.getInputStream()) {
            byte[] header = new byte[4];
            if (is.read(header) < 4) return false;

            boolean isPdf = (header[0] == 0x25 && header[1] == 0x50 && header[2] == 0x44 && header[3] == 0x46);
            boolean isJpeg = ((header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF);
            boolean isPng = ((header[0] & 0xFF) == 0x89 && (header[1] == 0x50 && header[2] == 0x4E && header[3] == 0x47);

            return isPdf || isJpeg || isPng;
        } catch (IOException e) {
            return false;
        }
    }

    public void validateRequiredDocuments(ClaimType claimType, List<String> uploadedDocumentTypes) {
        List<String> missingDocs = new ArrayList<>();
        for (String reqDoc : claimType.getRequiredDocuments()) {
            if (!uploadedDocumentTypes.contains(reqDoc)) {
                missingDocs.add(reqDoc);
            }
        }
        if (!missingDocs.isEmpty()) {
            throw new IllegalArgumentException("Missing required documents: " + missingDocs);
        }
    }
}
