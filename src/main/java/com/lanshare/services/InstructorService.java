
package com.lanshare.services;

import com.lanshare.models.Classroom;
import com.lanshare.models.User;
import com.lanshare.models.UserRole;
import com.lanshare.repositories.ClassroomRepository;

import java.util.List;
import java.util.UUID;

public class InstructorService {

    private final ClassroomRepository classroomRepository;

    public InstructorService() {
        this.classroomRepository = new ClassroomRepository();
    }

    // Create a classroom
    public Classroom createClassroom(
            User instructor,
            String name,
            String description
    ) {
        requireInstructor(instructor);

        Classroom classroom = new Classroom(
                UUID.randomUUID().toString(),
                instructor.getUserId(),
                name,
                description
        );

        classroomRepository.create(classroom);

        return classroom;
    }

    // Get all classrooms belonging to this instructor
    public List<Classroom> getMyClassrooms(User instructor) {
        requireInstructor(instructor);

        return classroomRepository.findByInstructorId(
                instructor.getUserId()
        );
    }

    // Get active classrooms belonging to this instructor
    public List<Classroom> getMyActiveClassrooms(User instructor) {
        requireInstructor(instructor);

        return classroomRepository.findActiveByInstructorId(
                instructor.getUserId()
        );
    }

    // Retrieve one of the instructor's classrooms
    public Classroom getClassroom(
            User instructor,
            String classroomId
    ) {
        requireInstructor(instructor);
        validateId(classroomId);

        Classroom classroom =
                classroomRepository.findById(classroomId);

        if (classroom == null ||
                !classroom.getInstructorId().equals(instructor.getUserId())) {
            return null;
        }

        return classroom;
    }

    // Update classroom information
    public void updateClassroom(
            User instructor,
            String classroomId,
            String name,
            String description
    ) {
        Classroom classroom = getClassroom(instructor, classroomId);

        if (classroom == null) {
            throw new IllegalArgumentException(
                    "Classroom not found or access denied."
            );
        }

        classroom.setName(name);
        classroom.setDescription(description);

        classroomRepository.update(classroom);
    }

    // Deactivate a classroom
    public void deactivateClassroom(
            User instructor,
            String classroomId
    ) {
        changeClassroomStatus(instructor, classroomId, false);
    }

    // Reactivate a classroom
    public void activateClassroom(
            User instructor,
            String classroomId
    ) {
        changeClassroomStatus(instructor, classroomId, true);
    }

    private void changeClassroomStatus(
            User instructor,
            String classroomId,
            boolean active
    ) {
        Classroom classroom = getClassroom(instructor, classroomId);

        if (classroom == null) {
            throw new IllegalArgumentException(
                    "Classroom not found or access denied."
            );
        }

        if (active) {
            classroom.activate();
        } else {
            classroom.deactivate();
        }

        classroomRepository.updateActiveStatus(classroomId, active);
    }

    private void requireInstructor(User instructor) {
        if (instructor == null
                || instructor.getRole() != UserRole.INSTRUCTOR
                || !instructor.isActive()) {
            throw new SecurityException(
                    "An active instructor account is required."
            );
        }
    }

    private void validateId(String classroomId) {
        if (classroomId == null || classroomId.isBlank()) {
            throw new IllegalArgumentException(
                    "Classroom ID is required."
            );
        }
    }
}
