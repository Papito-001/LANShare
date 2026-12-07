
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

public class SubmissionDownloadService {

    private final SubmissionRepository submissionRepository;
    private final AssignmentRepository assignmentRepository;
    private final MembershipRepository membershipRepository;
    private final FileStorageService fileStorageService;

    public SubmissionDownloadService(
            SubmissionRepository submissionRepository,
            AssignmentRepository assignmentRepository,
            MembershipRepository membershipRepository,
            FileStorageService fileStorageService) {

        this.submissionRepository = submissionRepository;
        this.assignmentRepository = assignmentRepository;
        this.membershipRepository = membershipRepository;
        this.fileStorageService = fileStorageService;
    }

    public DownloadedFile downloadSubmission(
            User requester,
            String submissionId) throws IOException {

        if (requester == null || !requester.isActive()) {
            throw new SecurityException("Active account required.");
        }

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
            throw new IllegalStateException(
                    "The assignment associated with this submission was not found.");
        }

        if (requester.getRole() == UserRole.STUDENT) {

            if (!submission.getStudentId().equals(requester.getUserId())) {
                throw new SecurityException(
                        "You can only download your own submissions.");
            }

            ClassroomMembership membership =
                    membershipRepository.findByClassroomAndStudent(
                            assignment.getClassroomId(),
                            requester.getUserId()
                    );

            if (membership == null || !membership.isActive()) {
                throw new SecurityException(
                        "Active classroom membership required.");
            }

        } else if (requester.getRole() == UserRole.INSTRUCTOR) {

            if (!assignment.getInstructorId().equals(requester.getUserId())) {
                throw new SecurityException(
                        "You do not own this assignment.");
            }

        } else {
            throw new SecurityException(
                    "You do not have permission to download this submission.");
        }

        InputStream inputStream =
                fileStorageService.openStoredFile(submission.getFilePath());

        return new DownloadedFile(
                submission.getFileName(),
                submission.getFileSize(),
                inputStream
        );
    }

    public record DownloadedFile(
            String fileName,
            long fileSize,
            InputStream inputStream) implements AutoCloseable {

        @Override
        public void close() throws IOException {
            inputStream.close();
        }
    }
}
