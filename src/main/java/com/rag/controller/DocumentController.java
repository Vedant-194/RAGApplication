package com.rag.controller;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import com.rag.service.DocumentIngestionService;
import com.rag.service.DocumentIngestionService.IngestionResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Exposes endpoints for adding text and uploaded files to the knowledge base. */
@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentIngestionService ingestionService;

    public DocumentController(DocumentIngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @PostMapping("/text")
    public IngestionResult ingestText(@Valid @RequestBody TextDocumentRequest request) {
        return this.ingestionService.ingestText(request.content(), request.source());
    }

    @PostMapping(path = "/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public List<IngestionResult> ingestFiles(@RequestPart("files") MultipartFile[] files) {
        return Arrays.stream(files)
                .map(this::ingestFile)
                .toList();
    }

    private IngestionResult ingestFile(MultipartFile file) {
        try {
            return this.ingestionService.ingestFile(file);
        }
        catch (IOException ex) {
            throw new IllegalArgumentException("Unable to ingest file: " + file.getOriginalFilename(), ex);
        }
    }

    /** Request body for ingesting a text document. */
    public record TextDocumentRequest(
            @NotBlank String content,
            String source) {
    }
}
