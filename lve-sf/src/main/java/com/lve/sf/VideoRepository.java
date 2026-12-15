package com.lve.sf;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VideoRepository extends JpaRepository<Video, Integer> {

    List<Video> findByClient_ClientIdOrderByCreatedAtDesc(Integer clientId);

    Optional<Video> findByVideoIdAndClient_ClientId(Integer videoId, Integer clientId);
}
