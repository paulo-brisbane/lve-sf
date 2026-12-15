package com.lve.sf;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/videos")
public class VideoController {

    private static final String SESSION_CLIENT_REF = "clientRef";

    private final VideoService videoService;
    private final ClientService clientService;
    private final VideoStorageService storageService;

    public VideoController(VideoService videoService,
                           ClientService clientService,
                           VideoStorageService storageService) {
        this.videoService = videoService;
        this.clientService = clientService;
        this.storageService = storageService;
    }

    public record VideoRequest(String fileName, long fileSizeBytes, String mimeType, String storageUri) {}

    public record VideoResponse(Integer videoId, String fileName, long fileSizeBytes,
                                String mimeType, String status, String storageUri) {

        static VideoResponse from(Video video) {
            return new VideoResponse(
                    video.getVideoId(),
                    video.getFileName(),
                    video.getFileSizeBytes(),
                    video.getMimeType(),
                    video.getStatus().name(),
                    video.getStorageUri());
        }
    }

    @PostMapping
    public ResponseEntity<VideoResponse> register(@RequestBody VideoRequest request,
                                                  HttpServletRequest httpRequest) {
        String clientRef = currentClientRef(httpRequest);
        if (clientRef == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        Video video = videoService.register(clientRef, request.fileName(), request.fileSizeBytes(),
                request.mimeType(), request.storageUri());
        return ResponseEntity.status(HttpStatus.CREATED).body(VideoResponse.from(video));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<VideoResponse> upload(@RequestParam("file") MultipartFile file,
                                                HttpServletRequest httpRequest) throws IOException {
        String clientRef = currentClientRef(httpRequest);
        if (clientRef == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (file.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }

        String storageUri = storageService.store(file);
        try {
            Video video = videoService.register(clientRef, file.getOriginalFilename(),
                    file.getSize(), file.getContentType(), storageUri);
            return ResponseEntity.status(HttpStatus.CREATED).body(VideoResponse.from(video));
        } catch (RuntimeException ex) {
            // Se o banco falhar, remove o arquivo para não deixar órfão no disco
            Files.deleteIfExists(Path.of(storageUri));
            throw ex;
        }
    }

    @GetMapping
    public ResponseEntity<List<VideoResponse>> list(HttpServletRequest httpRequest) {
        Integer clientId = currentClientId(httpRequest);
        if (clientId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(videoService.listByClient(clientId).stream()
                .map(VideoResponse::from)
                .toList());
    }

    @GetMapping("/{videoId}")
    public ResponseEntity<VideoResponse> get(@PathVariable Integer videoId,
                                             HttpServletRequest httpRequest) {
        Integer clientId = currentClientId(httpRequest);
        if (clientId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return videoService.findForClient(videoId, clientId)
                .map(video -> ResponseEntity.ok(VideoResponse.from(video)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    private String currentClientRef(HttpServletRequest httpRequest) {
        HttpSession session = httpRequest.getSession(false);
        if (session == null || !(session.getAttribute(SESSION_CLIENT_REF) instanceof String ref)) {
            return null;
        }
        return ref;
    }

    private Integer currentClientId(HttpServletRequest httpRequest) {
        String clientRef = currentClientRef(httpRequest);
        if (clientRef == null) {
            return null;
        }
        return clientService.signIn(clientRef)
                .map(Client::getClientId)
                .orElse(null);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(NoSuchElementException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }
}
