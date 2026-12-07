
package com.lanshare.services;

import com.lanshare.models.*;
import com.lanshare.repositories.AssignmentRepository;
import com.lanshare.repositories.ClassroomRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final ClassroomRepository classroomRepository;
    private final MembershipService membershipService = new MembershipService();

    public AssignmentService() {
        assignmentRepository = new AssignmentRepository();
        classroomRepository = new ClassroomRepository();
    }

    public Assignment createAssignment(
            User instructor,
            String classroomId,
            String title,
            String instructions,
            Instant deadline,
            String attachmentPath,
            long maxSubmissionSize
    ) {

        requireInstructor(instructor);

        Classroom classroom = getOwnedClassroom(
                instructor, classroomId
        );

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "Assignment title cannot be empty."
            );
        }

        if (instructions == null || instructions.isBlank()) {
            throw new IllegalArgumentException(
                    "Assignment instructions cannot be empty."
            );
        }

        if (deadline == null || !deadline.isAfter(Instant.now())) {
            throw new IllegalArgumentException(
                    "Assignment deadline must be in the future."
            );
        }

        if (maxSubmissionSize <= 0) {
            throw new IllegalArgumentException(
                    "Maximum submission size must be positive."
            );
        }

        Assignment assignment = new Assignment(
                UUID.randomUUID().toString(),
                classroom.getClassroomId(),
                instructor.getUserId(),
                title.trim(),
                instructions.trim(),
                deadline,
                attachmentPath,
                maxSubmissionSize
        );

        assignmentRepository.create(assignment);

        return assignment;
    }

    public List<Assignment> getClassroomAssignments(
            User instructor, String classroomId
    ) {

        requireInstructor(instructor);
        getOwnedClassroom(instructor, classroomId);

        return assignmentRepository.findByClassroom(classroomId);
    }

    public List<Assignment> getPublishedAssignments(
            User student, String classroomId
    ) {

        requireStudent(student);

        boolean enrolled = false;
        for (MembershipService.StudentClassroom classroom : membershipService.getMyClassrooms(student)) {
            if (classroom.classroomId().equals(classroomId)) {
                enrolled = true;
                break;
            }
        }

        if (!enrolled) {
            throw new SecurityException(
                    "You are not enrolled in this classroom."
            );
        }

        return assignmentRepository.findStudentVisibleByClassroom(classroomId);
    }

    public Assignment getAssignment(
            User instructor, String assignmentId
    ) {

        requireInstructor(instructor);

        Assignment assignment = findAssignment(assignmentId);

        if (!assignment.getInstructorId().equals(instructor.getUserId())) {
            throw new SecurityException("Access denied.");
        }

        return assignment;
    }

    public Assignment updateAssignment(
            User instructor,
            String assignmentId,
            String title,
            String instructions,
            Instant deadline,
            String attachmentPath,
            long maxSubmissionSize
    ) {

        Assignment assignment = getAssignment(
                instructor, assignmentId
        );

        if (assignment.getStatus() != AssignmentStatus.DRAFT) {
            throw new IllegalStateException(
                    "Only draft assignments can be edited."
            );
        }

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "Assignment title cannot be empty."
            );
        }

        if (instructions == null || instructions.isBlank()) {
            throw new IllegalArgumentException(
                    "Assignment instructions cannot be empty."
            );
        }

        if (deadline == null || !deadline.isAfter(Instant.now())) {
            throw new IllegalArgumentException(
                    "Assignment deadline must be in the future."
            );
        }

        assignment.setTitle(title.trim());
        assignment.setInstructions(instructions.trim());
        assignment.setDeadline(deadline);
        assignment.setAttachmentPath(attachmentPath);
        assignment.setMaxSubmissionSize(maxSubmissionSize);

        assignmentRepository.update(assignment);

        return assignment;
    }

    public void publishAssignment(
            User instructor, String assignmentId
    ) {

        Assignment assignment = getAssignment(
                instructor, assignmentId
        );

        if (!assignment.getDeadline().isAfter(Instant.now())) {
            throw new IllegalStateException(
                    "Cannot publish an assignment with an expired deadline."
            );
        }

        assignment.publish();
        assignmentRepository.update(assignment);
    }

    public void closeAssignment(
            User instructor, String assignmentId
    ) {

        Assignment assignment = getAssignment(
                instructor, assignmentId
        );

        assignment.close();
        assignmentRepository.update(assignment);
    }

    private Assignment findAssignment(String assignmentId) {

        Assignment assignment =
                assignmentRepository.findById(assignmentId);

        if (assignment == null) {
            throw new IllegalArgumentException(
                    "Assignment not found."
            );
        }

        return assignment;
    }

    private Classroom getOwnedClassroom(
            User instructor, String classroomId
    ) {

        Classroom classroom =
                classroomRepository.findById(classroomId);

        if (classroom == null ||
                !classroom.isActive() ||
                !classroom.getInstructorId().equals(
                        instructor.getUserId()
                )) {

            throw new IllegalArgumentException(
                    "Classroom not found or access denied."
            );
        }

        return classroom;
    }

    private void requireInstructor(User user) {

        if (user == null ||
                user.getRole() != UserRole.INSTRUCTOR ||
                !user.isActive()) {

            throw new SecurityException(
                    "Instructor access required."
            );
        }
    }

    private void requireStudent(User user) {

        if (user == null ||
                user.getRole() != UserRole.STUDENT ||
                !user.isActive()) {

            throw new SecurityException(
                    "Student access required."
            );
        }
    }
}
