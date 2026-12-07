
package com.lanshare.models;

import java.time.Instant;
import java.util.Objects;
import com.fasterxml.jackson.annotation.JsonIgnore;

public class Submission {

    private final String submissionId;
    private final String assignmentId;
    private final String studentId;
    private final String fileName;
    private final String filePath;
    private final long fileSize;
    private final Instant submittedAt;

    private SubmissionStatus status;
    private String feedback;
    private String reviewedBy;
    private Instant reviewedAt;

    // Creating a new submission
    public Submission(
            String submissionId,
            String assignmentId,
            String studentId,
            String fileName,
            String filePath,
            long fileSize,
            Instant assignmentDeadline
    ) {

        this(
                submissionId,
                assignmentId,
                studentId,
                fileName,
                filePath,
                fileSize,
                Instant.now(),
                SubmissionStatus.SUBMITTED,
                "",
                null,
                null
        );


        if (assignmentDeadline == null) {
            throw new IllegalArgumentException(
                    "Assignment deadline cannot be null"
            );
        }

        if (submittedAt.isAfter(assignmentDeadline)) {
            this.status = SubmissionStatus.LATE;
        }
    }

    // Restoring an existing submission from MongoDB
    public Submission(
            String submissionId,
            String assignmentId,
            String studentId,
            String fileName,
            String filePath,
            long fileSize,
            Instant submittedAt,
            SubmissionStatus status,
            String feedback,
            String reviewedBy,
            Instant reviewedAt
    ) {

        if (submissionId == null || submissionId.isBlank()) {
            throw new IllegalArgumentException("Submission ID cannot be empty");
        }

        if (assignmentId == null || assignmentId.isBlank()) {
            throw new IllegalArgumentException("Assignment ID cannot be empty");
        }

        if (studentId == null || studentId.isBlank()) {
            throw new IllegalArgumentException("Student ID cannot be empty");
        }

        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("File name cannot be empty");
        }

        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("File path cannot be empty");
        }

        if (fileSize <= 0) {
            throw new IllegalArgumentException("File size must be positive");
        }

        this.submissionId = submissionId;
        this.assignmentId = assignmentId;
        this.studentId = studentId;
        this.fileName = fileName;
        this.filePath = filePath;
        this.fileSize = fileSize;
        this.submittedAt = Objects.requireNonNull(submittedAt);
        this.status = Objects.requireNonNull(status);
        this.feedback = feedback == null ? "" : feedback;
        this.reviewedBy = reviewedBy;
        this.reviewedAt = reviewedAt;
    }

    public void review(String instructorId, String feedback) {

        if (instructorId == null || instructorId.isBlank()) {
            throw new IllegalArgumentException("Instructor ID cannot be empty");
        }

        this.reviewedBy = instructorId;
        this.feedback = feedback == null ? "" : feedback.trim();
        this.reviewedAt = Instant.now();
        this.status = SubmissionStatus.REVIEWED;
    }

    public String getSubmissionId() {
        return submissionId;
    }

    public String getAssignmentId() {
        return assignmentId;
    }

    public String getStudentId() {
        return studentId;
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

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public SubmissionStatus getStatus() {
        return status;
    }

    public String getFeedback() {
        return feedback;
    }

    public String getReviewedBy() {
        return reviewedBy;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }
}
