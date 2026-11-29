package com.bo.knowledge.controller;

import com.bo.common.dto.ApiResponse;
import com.bo.knowledge.dto.DocumentResponse;
import com.bo.knowledge.repository.DocumentRepository;
import com.bo.knowledge.service.IngestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final IngestionService ingestionService;
    private final DocumentRepository documentRepository;

    /** Upload a .pdf or .md file (SUPERVISOR only, see SecurityConfig). */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<DocumentResponse>> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "title", required = false) String title) throws IOException {
        DocumentResponse doc = ingestionService.ingest(file.getOriginalFilename(), title, file.getBytes());
        HttpStatus status = doc.duplicate() ? HttpStatus.OK : HttpStatus.CREATED;
        String message = doc.duplicate() ? "Document already ingested" : "Document ingested";
        return ResponseEntity.status(status).body(ApiResponse.success(doc, message, status));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<DocumentResponse>>> list() {
        List<DocumentResponse> docs = documentRepository.findAll().stream()
                .map(d -> DocumentResponse.from(d, false))
                .toList();
        return ResponseEntity.ok(ApiResponse.successList(docs, "Documents fetched"));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> badFile(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(ApiResponse.error(ex.getMessage(), HttpStatus.BAD_REQUEST));
    }
}
