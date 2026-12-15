package com.lve.sf;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "video")
public class Video {

	public enum VideoStatus {
		Uploaded, Processing, Completed
	}

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "video_id", nullable = false, updatable = false)
	private Integer videoId;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "client_id", nullable = false, updatable = false)
	private Client client;

	@Column(name = "file_name", length = 255, nullable = false)
	private String fileName;

	@Column(name = "file_size_bytes", nullable = false)
	private Long fileSizeBytes;

	@Column(name = "mime_type", length = 100, nullable = false)
	private String mimeType;

	@Column(name = "storage_uri", nullable = false)
	private String storageUri;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", length = 20, nullable = false)
	private VideoStatus status = VideoStatus.Uploaded;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Video() {
		// required by JPA
	}

	public Video(Client client, String fileName, long fileSizeBytes, String mimeType, String storageUri) {
		this.client = client;
		this.fileName = fileName;
		this.fileSizeBytes = fileSizeBytes;
		this.mimeType = mimeType;
		this.storageUri = storageUri;
	}

	public Integer getVideoId() {
		return videoId;
	}

	public Client getClient() {
		return client;
	}

	public String getFileName() {
		return fileName;
	}

	public Long getFileSizeBytes() {
		return fileSizeBytes;
	}

	public String getMimeType() {
		return mimeType;
	}

	public String getStorageUri() {
		return storageUri;
	}

	public void setStorageUri(String storageUri) {
		this.storageUri = storageUri;
	}

	public VideoStatus getStatus() {
		return status;
	}

	public void setStatus(VideoStatus status) {
		this.status = status;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}
}
