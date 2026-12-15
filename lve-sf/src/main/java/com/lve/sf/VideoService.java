package com.lve.sf;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VideoService {

    private static final long MAX_FILE_SIZE_BYTES = 2L * 1024 * 1024 * 1024; // 2 GB

    private final VideoRepository videoRepository;
    private final ClientRepository clientRepository;

    public VideoService(VideoRepository videoRepository, ClientRepository clientRepository) {
        this.videoRepository = videoRepository;
        this.clientRepository = clientRepository;
    }

    @Transactional
    public Video register(String clientRef, String fileName, long fileSizeBytes,
                          String mimeType, String storageUri) {
        if (fileSizeBytes <= 0 || fileSizeBytes > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("File size is out of the allowed range");
        }
        Client client = clientRepository.findByClientRef(clientRef)
                .orElseThrow(() -> new NoSuchElementException("Client not found"));
        return videoRepository.save(new Video(client, fileName, fileSizeBytes, mimeType, storageUri));
    }

    @Transactional(readOnly = true)
    public List<Video> listByClient(Integer clientId) {
        return videoRepository.findByClient_ClientIdOrderByCreatedAtDesc(clientId);
    }

    @Transactional(readOnly = true)
    public Optional<Video> findForClient(Integer videoId, Integer clientId) {
        return videoRepository.findByVideoIdAndClient_ClientId(videoId, clientId);
    }
}
