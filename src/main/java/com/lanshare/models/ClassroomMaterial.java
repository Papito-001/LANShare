
package com.lanshare.models;

import java.time.Instant;
import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonIgnore;

public class ClassroomMaterial {

    private final String materialId;
    private final String classroomId;
    private final String instructorId;
    private final String fileName;
    private final String filePath;
    private final long fileSize;
    private final Instant uploadedAt;

    private String title;
    private String description;
    private boolean available;

    // New material
    public ClassroomMaterial(
            String materialId,
            String classroomId,
            String instructorId,
            String fileName,
            String filePath,
            long fileSize,
            String title,
            String description) {

        this(
                materialId,
                classroomId,
                instructorId,
                fileName,
                filePath,
                fileSize,
                title,
                description,
                Instant.now(),
                true
        );
    }

    // Restore material from database
    public ClassroomMaterial(
            String materialId,
            String classroomId,
            String instructorId,
            String fileName,
            String filePath,
            long fileSize,
            String title,
            String description,
            Instant uploadedAt,
            boolean available) {

        this.materialId = Objects.requireNonNull(materialId);
        this.classroomId = Objects.requireNonNull(classroomId);
        this.instructorId = Objects.requireNonNull(instructorId);
        this.fileName = Objects.requireNonNull(fileName);
        this.filePath = Objects.requireNonNull(filePath);
        this.uploadedAt = Objects.requireNonNull(uploadedAt);

        if (fileSize <= 0) {
            throw new IllegalArgumentException("File size must be positive.");
        }

        this.fileSize = fileSize;
        this.title = Objects.requireNonNull(title);
        this.description = description == null ? "" : description;
        this.available = available;
    }

    public void updateDetails(String title, String description) {

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Title cannot be empty.");
        }

        this.title = title.trim();
        this.description = description == null ? "" : description.trim();
    }

    public void makeUnavailable() {
        available = false;
    }

    public void makeAvailable() {
        available = true;
    }

    public String getMaterialId() {
        return materialId;
    }

    public String getClassroomId() {
        return classroomId;
    }

    public String getInstructorId() {
        return instructorId;
    }

    public String getFileName() {
        return fileName;
    }

    @JsonIgnore
    public String getFilePath() {
        return filePath;
    }

    public long getFileSize() {
        return fileSize;
    }

    public Instant getUploadedAt() {
        return uploadedAt;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public boolean isAvailable() {
        return available;
    }
}
