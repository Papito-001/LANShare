
package com.lanshare.services;

import com.lanshare.models.Classroom;
import com.lanshare.models.ClassroomMaterial;
import com.lanshare.models.ClassroomMembership;
import com.lanshare.models.User;
import com.lanshare.models.UserRole;
import com.lanshare.repositories.ClassroomMaterialRepository;
import com.lanshare.repositories.ClassroomRepository;
import com.lanshare.repositories.MembershipRepository;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;

public class ClassroomMaterialService {

    private final ClassroomMaterialRepository materialRepository;
    private final ClassroomRepository classroomRepository;
    private final MembershipRepository membershipRepository;
    private final FileStorageService fileStorageService;

    public ClassroomMaterialService(
            ClassroomMaterialRepository materialRepository,
            ClassroomRepository classroomRepository,
            MembershipRepository membershipRepository,
            FileStorageService fileStorageService) {

        this.materialRepository = materialRepository;
        this.classroomRepository = classroomRepository;
        this.membershipRepository = membershipRepository;
        this.fileStorageService = fileStorageService;
    }

    public ClassroomMaterial uploadMaterial(
            User instructor,
            String classroomId,
            String title,
            String description,
            String originalFileName,
            InputStream input,
            long maxFileSize) throws IOException {

        requireInstructor(instructor);

        Classroom classroom = classroomRepository.findById(classroomId);

        if (classroom == null || !classroom.isActive()) {
            throw new IllegalArgumentException("Active classroom not found.");
        }

        if (!classroom.getInstructorId().equals(instructor.getUserId())) {
            throw new SecurityException(
                    "You do not own this classroom.");
        }

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Material title is required.");
        }

        FileStorageService.StoredFile storedFile =
                fileStorageService.saveSubmissionFile(
                        input,
                        originalFileName,
                        maxFileSize
                );

        ClassroomMaterial material = new ClassroomMaterial(
                UUID.randomUUID().toString(),
                classroomId,
                instructor.getUserId(),
                storedFile.fileName(),
                storedFile.filePath(),
                storedFile.fileSize(),
                title.trim(),
                description
        );

        materialRepository.create(material);

        return material;
    }

    public List<ClassroomMaterial> getClassroomMaterials(
            User student,
            String classroomId) {

        requireStudent(student);
        requireActiveMembership(student, classroomId);

        return materialRepository.findAvailableByClassroom(classroomId);
    }

    public List<ClassroomMaterial> getInstructorMaterials(
            User instructor,
            String classroomId) {

        requireInstructor(instructor);

        Classroom classroom = classroomRepository.findById(classroomId);

        if (classroom == null
                || !classroom.getInstructorId().equals(instructor.getUserId())) {
            throw new SecurityException(
                    "You do not own this classroom.");
        }

        return materialRepository.findByClassroom(classroomId);
    }

    public ClassroomMaterial updateMaterialDetails(
            User instructor,
            String materialId,
            String title,
            String description) {

        requireInstructor(instructor);

        ClassroomMaterial material =
                materialRepository.findById(materialId);

        if (material == null) {
            throw new IllegalArgumentException("Material not found.");
        }

        requireMaterialOwnership(instructor, material);

        material.updateDetails(title, description);
        materialRepository.update(material);

        return material;
    }

    public void removeMaterial(User instructor, String materialId) {

        requireInstructor(instructor);

        ClassroomMaterial material =
                materialRepository.findById(materialId);

        if (material == null) {
            throw new IllegalArgumentException("Material not found.");
        }

        requireMaterialOwnership(instructor, material);

        material.makeUnavailable();
        materialRepository.update(material);
    }

    public FileStorageService.StoredFileInfo downloadMaterial(
            User requester,
            String materialId) throws IOException {

        if (requester == null || !requester.isActive()) {
            throw new SecurityException("Active account required.");
        }

        ClassroomMaterial material =
                materialRepository.findById(materialId);

        if (material == null || !material.isAvailable()) {
            throw new IllegalArgumentException("Material not available.");
        }

        if (requester.getRole() == UserRole.STUDENT) {

            requireActiveMembership(requester, material.getClassroomId());

        } else if (requester.getRole() == UserRole.INSTRUCTOR) {

            requireMaterialOwnership(requester, material);

        } else {
            throw new SecurityException("Download access denied.");
        }

        InputStream file = fileStorageService.openStoredFile(
                material.getFilePath()
        );

        return new FileStorageService.StoredFileInfo(
                material.getFileName(),
                material.getFileSize(),
                file
        );
    }

    private void requireInstructor(User user) {

        if (user == null || !user.isActive()
                || user.getRole() != UserRole.INSTRUCTOR) {
            throw new SecurityException("Active instructor access required.");
        }
    }

    private void requireStudent(User user) {

        if (user == null || !user.isActive()
                || user.getRole() != UserRole.STUDENT) {
            throw new SecurityException("Active student access required.");
        }
    }

    private void requireActiveMembership(User student, String classroomId) {

        ClassroomMembership membership =
                membershipRepository.findByClassroomAndStudent(
                        classroomId,
                        student.getUserId()
                );

        if (membership == null || !membership.isActive()) {
            throw new SecurityException(
                    "Active classroom membership required.");
        }
    }

    private void requireMaterialOwnership(
            User instructor,
            ClassroomMaterial material) {

        if (!material.getInstructorId().equals(instructor.getUserId())) {
            throw new SecurityException(
                    "You do not own this material.");
        }
    }
}
