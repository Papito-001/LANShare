
package com.lanshare.services;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

public class FileStorageService {

    private final Path storageDirectory;

    public FileStorageService() {

        String configuredDirectory =
                System.getenv("LANSHARE_STORAGE_DIR");

        if (configuredDirectory == null || configuredDirectory.isBlank()) {
            configuredDirectory = "lanshare-data";
        }

        this.storageDirectory = Path.of(configuredDirectory)
                .toAbsolutePath()
                .normalize();
    }

    public StoredFile saveSubmissionFile(
            InputStream input,
            String originalFileName,
            long maxFileSize) throws IOException {

        if (input == null) {
            throw new IllegalArgumentException("Input stream cannot be null.");
        }

        if (maxFileSize <= 0) {
            throw new IllegalArgumentException("Invalid maximum file size.");
        }

        String safeFileName = sanitizeFileName(originalFileName);

        Files.createDirectories(storageDirectory);

        // Generate a unique name controlled by the server.
        String storedName = UUID.randomUUID() + ".upload";

        Path destination = storageDirectory.resolve(storedName)
                .normalize();

        if (!destination.startsWith(storageDirectory)) {
            throw new SecurityException("Invalid storage destination.");
        }

        long totalBytes = 0;

        try (OutputStream output = Files.newOutputStream(
                destination,
                StandardOpenOption.CREATE_NEW,
                StandardOpenOption.WRITE)) {

            byte[] buffer = new byte[8192];
            int bytesRead;

            while ((bytesRead = input.read(buffer)) != -1) {

                totalBytes += bytesRead;

                if (totalBytes > maxFileSize) {
                    throw new IOException(
                            "Uploaded file exceeds the maximum allowed size.");
                }

                output.write(buffer, 0, bytesRead);
            }

            if (totalBytes == 0) {
                throw new IOException("Uploaded file is empty.");
            }

        } catch (IOException | RuntimeException exception) {

            Files.deleteIfExists(destination);
            throw exception;
        }

        return new StoredFile(
                safeFileName,
                destination.toString(),
                totalBytes
        );
    }

    public InputStream openStoredFile(String storedFilePath) throws IOException {

        if (storedFilePath == null || storedFilePath.isBlank()) {
            throw new IllegalArgumentException("Invalid file path.");
        }

        Path realStorageDirectory = storageDirectory.toRealPath();

        Path requestedPath = Path.of(storedFilePath)
                .toAbsolutePath()
                .normalize();

        if (!requestedPath.startsWith(storageDirectory)) {
            throw new SecurityException("Access outside storage directory denied.");
        }

        Path realFilePath = requestedPath.toRealPath();

        // Also prevents a symlink inside storage from pointing outside it.
        if (!realFilePath.startsWith(realStorageDirectory)
                || !Files.isRegularFile(realFilePath)) {
            throw new SecurityException("Invalid stored file.");
        }

        return Files.newInputStream(realFilePath);
    }

    private String sanitizeFileName(String fileName) {

        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("Invalid file name.");
        }

        // Remove any directory information supplied by the client.
        String name = fileName.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);

        // Remove control characters.
        name = name.replaceAll("[\\p{Cntrl}]", "");

        name = name.trim();

        if (name.isBlank() || name.equals(".") || name.equals("..")) {
            throw new IllegalArgumentException("Invalid file name.");
        }

        return name;
    }

    public record StoredFile(
            String fileName,
            String filePath,
            long fileSize) {
    }

    public record StoredFileInfo(
            String fileName,
            long fileSize,
            InputStream inputStream) implements AutoCloseable {

        @Override
        public void close() throws IOException {
            inputStream.close();
        }
    }

    public void deleteStoredFile(String storedFilePath) {
        try {
            if (storedFilePath == null || storedFilePath.isBlank()) {
                return;
            }

            Path path = Path.of(storedFilePath).toAbsolutePath().normalize();

            if (path.startsWith(storageDirectory)) {
                Files.deleteIfExists(path);
            }
        } catch (IOException | RuntimeException ignored) {
            // Best-effort cleanup.
        }
    }
}
