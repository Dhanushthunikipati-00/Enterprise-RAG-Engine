package com.dhanush.repository;

import com.dhanush.entity.UploadedDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UploadedDocumentRepository
        extends JpaRepository<UploadedDocument, Long> {

    boolean existsByOwnerIdAndFileHash(
            Long ownerId,
            String fileHash);

    Optional<UploadedDocument> findByOwnerIdAndFileHash(
            Long ownerId,
            String fileHash);

    Optional<UploadedDocument> findByDocumentIdAndOwnerId(
            UUID documentId,
            Long ownerId);

    List<UploadedDocument> findAllByOwnerIdOrderByUploadedAtDesc(
            Long ownerId);

    long countByOwnerId(Long ownerId);
}