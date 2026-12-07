
package com.lanshare.models;

import java.security.SecureRandom;
import java.time.Instant;

public class Classroom {

    private static final String CODE_CHARS =
            "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private static final SecureRandom RANDOM = new SecureRandom();

    private final String classroomId;
    private final String instructorId;
    private final String joinCode;
    private final Instant createdAt;

    private String name;
    private String description;
    private boolean active;

    // New classroom
    public Classroom(
            String classroomId,
            String instructorId,
            String name,
            String description
    ) {
        this(
                classroomId,
                instructorId,
                name,
                description,
                generateJoinCode(),
                Instant.now(),
                true
        );
    }

    // Backward-compatible constructor
    public Classroom(
            String classroomId,
            String instructorId,
            String name,
            String description,
            Instant createdAt,
            boolean active
    ) {
        this(
                classroomId,
                instructorId,
                name,
                description,
                generateJoinCode(),
                createdAt,
                active
        );
    }

    // Full constructor for restoring from MongoDB
    public Classroom(
            String classroomId,
            String instructorId,
            String name,
            String description,
            String joinCode,
            Instant createdAt,
            boolean active
    ) {
        if (classroomId == null || classroomId.isBlank()) {
            throw new IllegalArgumentException("Classroom ID cannot be empty.");
        }

        if (instructorId == null || instructorId.isBlank()) {
            throw new IllegalArgumentException("Instructor ID cannot be empty.");
        }

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Classroom name cannot be empty.");
        }

        if (joinCode == null || joinCode.isBlank()) {
            throw new IllegalArgumentException("Join code cannot be empty.");
        }

        if (createdAt == null) {
            throw new IllegalArgumentException("Creation date cannot be null.");
        }

        this.classroomId = classroomId;
        this.instructorId = instructorId;
        this.name = name.trim();
        this.description = description == null ? "" : description.trim();
        this.joinCode = joinCode;
        this.createdAt = createdAt;
        this.active = active;
    }

    private static String generateJoinCode() {
        StringBuilder code = new StringBuilder(8);

        for (int i = 0; i < 8; i++) {
            code.append(CODE_CHARS.charAt(
                    RANDOM.nextInt(CODE_CHARS.length())
            ));
        }

        return code.toString();
    }

    public String getClassroomId() {
        return classroomId;
    }

    public String getInstructorId() {
        return instructorId;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getJoinCode() {
        return joinCode;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public boolean isActive() {
        return active;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Classroom name cannot be empty.");
        }

        this.name = name.trim();
    }

    public void setDescription(String description) {
        this.description = description == null ? "" : description.trim();
    }

    public void deactivate() {
        active = false;
    }

    public void activate() {
        active = true;
    }
}
