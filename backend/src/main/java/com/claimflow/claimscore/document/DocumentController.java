package com.claimflow.claimscore.document;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/claims/{claimId}/documents")
public class DocumentController {

    private final DocumentValidationService validationService;

    public DocumentController(DocumentValidationService validationService) {
        this.validationService = validationService;
    }

    @PostMapping("/upload")
    public ResponseEntity<?> uploadDocument(
            @PathVariable Long claimId,
            @RequestParam("documentType") String documentType,
            @RequestParam("file") MultipartFile file) {
        try {
            validationService.validateFile(file);
            return ResponseEntity.ok(Map.of(
                    "message", "Document validated and uploaded",
                    "claimId", claimId,
                    "documentType", documentType,
                    "fileName", file.getOriginalFilename()
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/verify-completeness")
    public ResponseEntity<?> verifyClaimDocuments(
            @PathVariable Long claimId,
            @RequestParam("claimType") ClaimType claimType,
            @RequestBody List<String> uploadedDocumentTypes) {
        try {
            validationService.validateRequiredDocuments(claimType, uploadedDocumentTypes);
            return ResponseEntity.ok(Map.of("status", "COMPLETE", "message", "All required documents verified."));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("status", "INCOMPLETE", "error", e.getMessage()));
        }
    }
}
