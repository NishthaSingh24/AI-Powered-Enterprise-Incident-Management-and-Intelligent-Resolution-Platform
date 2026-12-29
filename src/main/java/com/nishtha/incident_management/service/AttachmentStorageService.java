
package com.nishtha.incident_management.service;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class AttachmentStorageService {

    private final Path storageLocation;

    public AttachmentStorageService(Path attachmentStorageLocation)
            throws IOException {

        this.storageLocation = attachmentStorageLocation;
        Files.createDirectories(this.storageLocation);
    }

    public String storeFile(
            byte[] fileBytes,
            String originalFileName) throws IOException {

        String extension = "";

        int extensionIndex = originalFileName.lastIndexOf(".");

        if (extensionIndex >= 0) {
            extension = originalFileName.substring(extensionIndex);
        }

        String storedFileName = UUID.randomUUID() + extension;

        Path targetLocation = storageLocation
                .resolve(storedFileName)
                .normalize();

        if (!targetLocation.startsWith(storageLocation)) {
            throw new IOException("Invalid file storage path.");
        }

        Files.copy(
                new java.io.ByteArrayInputStream(fileBytes),
                targetLocation,
                StandardCopyOption.REPLACE_EXISTING
        );

        return storedFileName;
    }

    public byte[] loadFile(String storedFileName) throws IOException {

        Path filePath = storageLocation
                .resolve(storedFileName)
                .normalize();

        if (!filePath.startsWith(storageLocation)) {
            throw new IOException("Invalid file path.");
        }

        return Files.readAllBytes(filePath);
    }

    public void deleteFile(String storedFileName) throws IOException {

        Path filePath = storageLocation
                .resolve(storedFileName)
                .normalize();

        if (!filePath.startsWith(storageLocation)) {
            throw new IOException("Invalid file path.");
        }

        Files.deleteIfExists(filePath);
    }
}
