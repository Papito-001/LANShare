
package com.lanshare.models;

import java.time.Instant;
import java.util.Objects;

public class Assignment {

    private final String assignmentId;
    private final String classroomId;
    private final String instructorId;
    private final Instant createdAt;

    private String title;
    private String instructions;
    private Instant deadline;
    private String attachmentPath;
    private long maxSubmissionSize;
    private AssignmentStatus status;

    // New assignment
    public Assignment(String assignmentId, String classroomId,
                      String instructorId, String title,
                      String instructions, Instant deadline,
                      String attachmentPath, long maxSubmissionSize) {

        this(assignmentId, classroomId, instructorId, title,
                instructions, deadline, attachmentPath,
                maxSubmissionSize, Instant.now(), AssignmentStatus.DRAFT);
    }

    // Restore assignment from MongoDB
    public Assignment(String assignmentId, String classroomId,
                      String instructorId, String title,
                      String instructions, Instant deadline,
                      String attachmentPath, long maxSubmissionSize,
                      Instant createdAt, AssignmentStatus status) {

        this.assignmentId = Objects.requireNonNull(assignmentId);
        this.classroomId = Objects.requireNonNull(classroomId);
        this.instructorId = Objects.requireNonNull(instructorId);
        this.title = Objects.requireNonNull(title);
        this.instructions = Objects.requireNonNull(instructions);
        this.deadline = Objects.requireNonNull(deadline);
        this.attachmentPath = attachmentPath;
        this.createdAt = Objects.requireNonNull(createdAt);
        this.status = Objects.requireNonNull(status);

        if (maxSubmissionSize <= 0) {
            throw new IllegalArgumentException(
                    "Maximum submission size must be positive."
            );
        }

        this.maxSubmissionSize = maxSubmissionSize;
    }

    public void setTitle(String title) {
        this.title = Objects.requireNonNull(title);
    }

    public void setInstructions(String instructions) {
        this.instructions = Objects.requireNonNull(instructions);
    }

    public void setDeadline(Instant deadline) {
        this.deadline = Objects.requireNonNull(deadline);
    }

    public void setAttachmentPath(String attachmentPath) {
        this.attachmentPath = attachmentPath;
    }

    public void setMaxSubmissionSize(long maxSubmissionSize) {
        if (maxSubmissionSize <= 0) {
            throw new IllegalArgumentException(
                    "Maximum submission size must be positive."
            );
        }

        this.maxSubmissionSize = maxSubmissionSize;
    }

    public void publish() {
        if (status != AssignmentStatus.DRAFT) {
            throw new IllegalStateException(
                    "Only draft assignments can be published."
            );
        }

        status = AssignmentStatus.PUBLISHED;
    }

    public void close() {
        if (status != AssignmentStatus.PUBLISHED) {
            throw new IllegalStateException(
                    "Only published assignments can be closed."
            );
        }

        status = AssignmentStatus.CLOSED;
    }

    public boolean acceptsSubmissions() {
        return status == AssignmentStatus.PUBLISHED
                && Instant.now().isBefore(deadline);
    }

    public String getAssignmentId() {
        return assignmentId;
    }

    public String getClassroomId() {
        return classroomId;
    }

    public String getInstructorId() {
        return instructorId;
    }

    public String getTitle() {
        return title;
    }

    public String getInstructions() {
        return instructions;
    }

    public Instant getDeadline() {
        return deadline;
    }

    public String getAttachmentPath() {
        return attachmentPath;
    }

    public long getMaxSubmissionSize() {
        return maxSubmissionSize;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public AssignmentStatus getStatus() {
        return status;
    }
}
