
package com.lanshare.services;

import com.lanshare.models.Assignment;
import com.lanshare.models.ClassroomMembership;
import com.lanshare.models.Submission;
import com.lanshare.models.User;
import com.lanshare.models.UserRole;
import com.lanshare.repositories.AssignmentRepository;
import com.lanshare.repositories.MembershipRepository;
import com.lanshare.repositories.SubmissionRepository;
import java.io.IOException;
import java.io.InputStream;
import com.lanshare.repositories.UserRepository;
import com.lanshare.models.SubmissionStatus;

import java.util.List;
import java.util.UUID;

public class SubmissionService {

    private final SubmissionRepository submissionRepository;
    private final AssignmentRepository assignmentRepository;
    private final MembershipRepository membershipRepository;
    private final FileStorageService fileStorageService;
    private final UserRepository userRepository;

    public SubmissionService(
            SubmissionRepository submissionRepository,
            AssignmentRepository assignmentRepository,
            MembershipRepository membershipRepository,
            FileStorageService fileStorageService,
            UserRepository userRepository) {

        this.submissionRepository = submissionRepository;
        this.assignmentRepository = assignmentRepository;
        this.membershipRepository = membershipRepository;
        this.fileStorageService = fileStorageService;
        this.userRepository = userRepository;
    }

    public Submission submitAssignment(
            User student,
            String assignmentId,
            String fileName,
            String storedFilePath,
            long fileSize) {

        requireStudent(student);

        Assignment assignment =
                assignmentRepository.findById(assignmentId);

        if (assignment == null) {
            throw new IllegalArgumentException("Assignment not found.");
        }

        if (!assignment.acceptsSubmissions()) {
            throw new IllegalStateException(
                    "This assignment is not currently accepting submissions.");
        }

        if (fileSize <= 0) {
            throw new IllegalArgumentException("Invalid file size.");
        }

        if (fileSize > assignment.getMaxSubmissionSize()) {
            throw new IllegalArgumentException(
                    "File exceeds the maximum allowed submission size.");
        }

        requireActiveMembership(student, assignment);

        Submission existing = submissionRepository
                .findByAssignmentAndStudent(
                        assignmentId,
                        student.getUserId()
                );

        if (existing != null) {
            throw new IllegalStateException(
                    "You have already submitted this assignment.");
        }

        Submission submission = new Submission(
                UUID.randomUUID().toString(),
                assignmentId,
                student.getUserId(),
                fileName,
                storedFilePath,
                fileSize,
                assignment.getDeadline()
        );

        submissionRepository.create(submission);

        return submission;
    }

    public Submission getMySubmission(
            User student,
            String assignmentId) {

        requireStudent(student);

        Assignment assignment =
                assignmentRepository.findById(assignmentId);

        if (assignment == null) {
            throw new IllegalArgumentException("Assignment not found.");
        }

        requireActiveMembership(student, assignment);

        return submissionRepository.findByAssignmentAndStudent(
                assignmentId,
                student.getUserId()
        );
    }

    public List<Submission> getMySubmissions(User student) {

        requireStudent(student);

        return submissionRepository.findByStudent(student.getUserId());
    }

    public List<Submission> getAssignmentSubmissions(
            User instructor,
            String assignmentId) {

        requireInstructor(instructor);

        Assignment assignment =
                assignmentRepository.findById(assignmentId);

        if (assignment == null) {
            throw new IllegalArgumentException("Assignment not found.");
        }

        requireAssignmentOwnership(instructor, assignment);

        return submissionRepository.findByAssignment(assignmentId);
    }

    public Submission reviewSubmission(
            User instructor,
            String submissionId,
            String feedback) {

        requireInstructor(instructor);

        Submission submission =
                submissionRepository.findById(submissionId);

        if (submission == null) {
            throw new IllegalArgumentException("Submission not found.");
        }

        Assignment assignment =
                assignmentRepository.findById(
                        submission.getAssignmentId()
                );

        if (assignment == null) {
            throw new IllegalArgumentException("Assignment not found.");
        }

        requireAssignmentOwnership(instructor, assignment);

        if (feedback == null || feedback.isBlank()) {
            throw new IllegalArgumentException("Feedback cannot be empty.");
        }

        submission.review(instructor.getUserId(), feedback.trim());

        submissionRepository.update(submission);

        return submission;
    }

    public record SubmissionView(
            String submissionId,
            String assignmentId,
            String studentId,
            String studentName,
            String studentUsername,
            String fileName,
            long fileSize,
            java.time.Instant submittedAt,
            SubmissionStatus status,
            String feedback,
            java.time.Instant reviewedAt) {
    }

    public List<SubmissionView> getAssignmentSubmissionsWithNames(
            User instructor, String assignmentId) {

        requireInstructor(instructor);

        Assignment assignment = assignmentRepository.findById(assignmentId);

        if (assignment == null) {
            throw new IllegalArgumentException("Assignment not found.");
        }

        requireAssignmentOwnership(instructor, assignment);

        List<SubmissionView> result = new java.util.ArrayList<>();

        for (Submission s : submissionRepository.findByAssignment(assignmentId)) {
            User student = userRepository.findById(s.getStudentId());

            result.add(new SubmissionView(
                    s.getSubmissionId(),
                    s.getAssignmentId(),
                    s.getStudentId(),
                    student == null ? "Unknown" : student.getFullName(),
                    student == null ? "" : student.getUsername(),
                    s.getFileName(),
                    s.getFileSize(),
                    s.getSubmittedAt(),
                    s.getStatus(),
                    s.getFeedback(),
                    s.getReviewedAt()
            ));
        }

        return result;
    }

    private void requireStudent(User user) {

        if (user == null
                || !user.isActive()
                || user.getRole() != UserRole.STUDENT) {

            throw new SecurityException("Active student access required.");
        }
    }
    public Submission submitAssignmentFile(
            User student,
            String assignmentId,
            String fileName,
            InputStream input) throws IOException {

        requireStudent(student);

        Assignment assignment =
                assignmentRepository.findById(assignmentId);

        if (assignment == null) {
            throw new IllegalArgumentException("Assignment not found.");
        }

        if (!assignment.acceptsSubmissions()) {
            throw new IllegalStateException(
                    "This assignment is not currently accepting submissions.");
        }

        requireActiveMembership(student, assignment);

        if (submissionRepository.findByAssignmentAndStudent(
                assignmentId, student.getUserId()) != null) {
            throw new IllegalStateException(
                    "You have already submitted this assignment.");
        }

        FileStorageService.StoredFile stored =
                fileStorageService.saveSubmissionFile(
                        input,
                        fileName,
                        assignment.getMaxSubmissionSize()
                );

        try {
            Submission submission = new Submission(
                    UUID.randomUUID().toString(),
                    assignmentId,
                    student.getUserId(),
                    stored.fileName(),
                    stored.filePath(),
                    stored.fileSize(),
                    assignment.getDeadline()
            );

            submissionRepository.create(submission);

            return submission;

        } catch (RuntimeException exception) {
            fileStorageService.deleteStoredFile(stored.filePath());
            throw exception;
        }
    }

    private void requireInstructor(User user) {

        if (user == null
                || !user.isActive()
                || user.getRole() != UserRole.INSTRUCTOR) {

            throw new SecurityException("Active instructor access required.");
        }
    }

    private void requireActiveMembership(
            User student,
            Assignment assignment) {

        ClassroomMembership membership =
                membershipRepository.findByClassroomAndStudent(
                        assignment.getClassroomId(),
                        student.getUserId()
                );

        if (membership == null || !membership.isActive()) {
            throw new SecurityException(
                    "You are not an active member of this classroom.");
        }
    }

    private void requireAssignmentOwnership(
            User instructor,
            Assignment assignment) {

        if (!assignment.getInstructorId().equals(instructor.getUserId())) {
            throw new SecurityException(
                    "You do not have permission to manage this assignment.");
        }
    }
}
