package com.eventsphere.registration.controller;

import com.eventsphere.registration.dto.RegistrationDtos.RegistrationResponse;
import com.eventsphere.registration.dto.RegistrationDtos.SubmitRegistrationRequest;
import com.eventsphere.registration.service.ParticipantFileService;
import com.eventsphere.registration.service.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/public/registrations")
public class PublicRegistrationController {

    private final RegistrationService registrationService;
    private final ParticipantFileService participantFileService;

    public PublicRegistrationController(
            RegistrationService registrationService,
            ParticipantFileService participantFileService
    ) {
        this.registrationService = registrationService;
        this.participantFileService = participantFileService;
    }

    @PostMapping("/events/{eventId}")
    public ResponseEntity<RegistrationResponse> submitRegistration(
            @PathVariable Long eventId,
            @Valid @RequestBody SubmitRegistrationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(registrationService.registerParticipant(eventId, request));
    }

    @PostMapping("/upload")
    public ResponseEntity<Map<String, String>> uploadParticipantFile(@RequestParam("file") MultipartFile file) {
        String url = participantFileService.storeFile(file);
        return ResponseEntity.ok(Map.of("url", url));
    }

    @GetMapping("/files/{filename}")
    public ResponseEntity<Resource> getParticipantFile(@PathVariable String filename) {
        Resource resource = participantFileService.loadFile(filename);
        MediaType type = filename.endsWith(".pdf") ? MediaType.APPLICATION_PDF
                : filename.endsWith(".png") ? MediaType.IMAGE_PNG
                : filename.endsWith(".webp") ? MediaType.parseMediaType("image/webp")
                : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                .contentType(type)
                .body(resource);
    }
}
