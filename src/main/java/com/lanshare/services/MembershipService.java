
package com.lanshare.services;

import com.lanshare.models.Classroom;
import com.lanshare.models.ClassroomMembership;
import com.lanshare.models.User;
import com.lanshare.models.UserRole;
import com.lanshare.repositories.ClassroomRepository;
import com.lanshare.repositories.MembershipRepository;
import com.lanshare.repositories.UserRepository;
import java.time.Instant;
import java.util.ArrayList;

import java.util.List;
import java.util.UUID;

public class MembershipService {

    private final MembershipRepository membershipRepository;
    private final ClassroomRepository classroomRepository;
    private final UserRepository userRepository;

    public MembershipService() {
        this.membershipRepository = new MembershipRepository();
        this.classroomRepository = new ClassroomRepository();
        this.userRepository = new UserRepository();
    }

    // Instructor enrols an existing student
    public ClassroomMembership enrolStudent(
            User instructor,
            String classroomId,
            String studentId
    ) {
        requireActiveUser(instructor, UserRole.INSTRUCTOR);

        Classroom classroom = getOwnedActiveClassroom(
                instructor,
                classroomId
        );

        User student = userRepository.findById(studentId);

        if (student == null || !student.isActive()
                || student.getRole() != UserRole.STUDENT) {
            throw new IllegalArgumentException(
                    "An active student account is required."
            );
        }

        return addOrReactivateMembership(classroom, student);
    }

    // Student joins using a classroom join code
    public ClassroomMembership joinClassroom(
            User student,
            String joinCode
    ) {
        requireActiveUser(student, UserRole.STUDENT);

        if (joinCode == null || joinCode.isBlank()) {
            throw new IllegalArgumentException("Join code is required.");
        }

        Classroom classroom =
                classroomRepository.findByJoinCode(joinCode.trim().toUpperCase());

        if (classroom == null || !classroom.isActive()) {
            throw new IllegalArgumentException(
                    "Classroom not found or no longer available."
            );
        }

        return addOrReactivateMembership(classroom, student);
    }

    // Instructor views enrolled students
    public List<ClassroomMembership> getClassroomMembers(
            User instructor,
            String classroomId
    ) {
        requireActiveUser(instructor, UserRole.INSTRUCTOR);

        getOwnedActiveClassroom(instructor, classroomId);

        return membershipRepository.findActiveByClassroom(classroomId);
    }

    // Student views their memberships
    public List<ClassroomMembership> getMyMemberships(User student) {
        requireActiveUser(student, UserRole.STUDENT);

        return membershipRepository.findByStudent(student.getUserId())
                .stream()
                .filter(ClassroomMembership::isActive)
                .toList();
    }

    public record StudentClassroom(
            String classroomId,
            String name,
            String description,
            String instructorName,
            Instant joinedAt) {
    }

    // Student views the classrooms they belong to, with names
    public List<StudentClassroom> getMyClassrooms(User student) {
        requireActiveUser(student, UserRole.STUDENT);

        List<StudentClassroom> result = new ArrayList<>();

        for (ClassroomMembership membership :
                membershipRepository.findByStudent(student.getUserId())) {

            if (!membership.isActive()) {
                continue;
            }

            Classroom classroom =
                    classroomRepository.findById(membership.getClassroomId());

            if (classroom == null || !classroom.isActive()) {
                continue;
            }

            User instructor =
                    userRepository.findById(classroom.getInstructorId());

            result.add(new StudentClassroom(
                    classroom.getClassroomId(),
                    classroom.getName(),
                    classroom.getDescription(),
                    instructor == null ? "Unknown" : instructor.getFullName(),
                    membership.getJoinedAt()
            ));
        }

        return result;
    }

    public record ClassroomStudent(
            String studentId,
            String fullName,
            String username,
            Instant joinedAt) {
    }

    // Instructor views enrolled students, with names
    public List<ClassroomStudent> getClassroomStudents(
            User instructor,
            String classroomId
    ) {
        requireActiveUser(instructor, UserRole.INSTRUCTOR);

        getOwnedActiveClassroom(instructor, classroomId);

        List<ClassroomStudent> result = new ArrayList<>();

        for (ClassroomMembership membership :
                membershipRepository.findActiveByClassroom(classroomId)) {

            User student = userRepository.findById(membership.getStudentId());

            if (student == null) {
                continue;
            }

            result.add(new ClassroomStudent(
                    student.getUserId(),
                    student.getFullName(),
                    student.getUsername(),
                    membership.getJoinedAt()
            ));
        }

        return result;
    }

    // Instructor removes a student from a classroom
    public void removeStudent(
            User instructor,
            String classroomId,
            String studentId
    ) {
        requireActiveUser(instructor, UserRole.INSTRUCTOR);

        getOwnedActiveClassroom(instructor, classroomId);

        ClassroomMembership membership =
                membershipRepository.findByClassroomAndStudent(
                        classroomId,
                        studentId
                );

        if (membership == null || !membership.isActive()) {
            throw new IllegalArgumentException(
                    "Active membership not found."
            );
        }

        membershipRepository.updateActiveStatus(
                membership.getMembershipId(),
                false
        );
    }

    private ClassroomMembership addOrReactivateMembership(
            Classroom classroom,
            User student
    ) {
        ClassroomMembership existing =
                membershipRepository.findByClassroomAndStudent(
                        classroom.getClassroomId(),
                        student.getUserId()
                );

        if (existing != null) {
            if (existing.isActive()) {
                throw new IllegalArgumentException(
                        "Student is already enrolled in this classroom."
                );
            }

            membershipRepository.updateActiveStatus(
                    existing.getMembershipId(),
                    true
            );

            return membershipRepository.findById(
                    existing.getMembershipId()
            );
        }

        ClassroomMembership membership = new ClassroomMembership(
                UUID.randomUUID().toString(),
                classroom.getClassroomId(),
                student.getUserId()
        );

        membershipRepository.create(membership);

        return membership;
    }

    private Classroom getOwnedActiveClassroom(
            User instructor,
            String classroomId
    ) {
        if (classroomId == null || classroomId.isBlank()) {
            throw new IllegalArgumentException("Classroom ID is required.");
        }

        Classroom classroom =
                classroomRepository.findById(classroomId);

        if (classroom == null
                || !classroom.isActive()
                || !classroom.getInstructorId().equals(instructor.getUserId())) {
            throw new IllegalArgumentException(
                    "Classroom not found or access denied."
            );
        }

        return classroom;
    }

    private void requireActiveUser(User user, UserRole requiredRole) {
        if (user == null
                || !user.isActive()
                || user.getRole() != requiredRole) {
            throw new SecurityException(
                    "An active " + requiredRole.name().toLowerCase()
                            + " account is required."
            );
        }
    }
}
