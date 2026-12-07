package com.lanshare.network;

import com.lanshare.models.*;
import com.lanshare.repositories.*;
import com.lanshare.services.ClassroomMaterialService;
import com.lanshare.services.ClientMaterialService;
import com.lanshare.services.FileStorageService;

import java.util.*;
import java.io.*;

public class MaterialRequestHandler {

    private final ClassroomMaterialService materialService;

    public MaterialRequestHandler() {
        this.materialService = new ClassroomMaterialService(
                new ClassroomMaterialRepository(),
                new ClassroomRepository(),
                new MembershipRepository(),
                new FileStorageService()
        );
    }

    public MaterialRequestHandler(ClassroomMaterialService materialService) {
        this.materialService = materialService;
    }
    public boolean handles(String messageType) {
        return ClientMaterialService.GET_MATERIALS.equals(messageType)
                || ClientMaterialService.UPLOAD_MATERIAL.equals(messageType)
                || ClientMaterialService.DELETE_MATERIAL.equals(messageType)
                || ClientMaterialService.DOWNLOAD_MATERIAL.equals(messageType);
    }

    private Object getMaterials(User user, String classroomId) {
        if (user.getRole() == UserRole.INSTRUCTOR) {
            List<ClassroomMaterial> found = materialService.getInstructorMaterials(user, classroomId);
            return found;
        }
        return materialService.getClassroomMaterials(user, classroomId);
    }

    public Object handle(User user, String messageType, Map<String, Object> payload) throws Exception {
        if (user == null) {
            throw new SecurityException("Not authenticated.");
        }
        if (payload == null) {
            throw new IllegalArgumentException("Missing request payload.");
        }

        switch (messageType) {
            case ClientMaterialService.GET_MATERIALS:
                return getMaterials(user, text(payload, "classroomId"));

            case ClientMaterialService.UPLOAD_MATERIAL:
                return uploadMaterial(user, payload);

            case ClientMaterialService.DELETE_MATERIAL:
                return deleteMaterial(user, text(payload, "materialId"));

            case ClientMaterialService.DOWNLOAD_MATERIAL:
                return downloadMaterial(user, text(payload, "materialId"));

            default:
                throw new IllegalArgumentException("Unsupported material request: " + messageType);
        }
    }

    private Object uploadMaterial(User user, Map<String, Object> payload) throws Exception {
        requireInstructor(user);

        String classroomId = text(payload, "classroomId");
        String title = text(payload, "title");
        String fileName = text(payload, "fileName");
        String encoded = text(payload, "contentBase64");
        Object descriptionValue = payload.get("description");
        String description = descriptionValue == null ? "" : descriptionValue.toString();

        byte[] content;
        try {
            content = Base64.getDecoder().decode(encoded);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("File content is not valid Base64.");
        }

        return materialService.uploadMaterial(
                user,
                classroomId,
                title,
                description,
                fileName,
                new ByteArrayInputStream(content),
                20L * 1024 * 1024
        );
    }

    private Object deleteMaterial(User user, String materialId) {
        requireInstructor(user);
        materialService.removeMaterial(user, materialId);
        return Map.of("deleted", true);
    }

    private Object downloadMaterial(User user, String materialId) throws Exception {
        FileStorageService.StoredFileInfo info = materialService.downloadMaterial(user, materialId);

        byte[] content;
        try (InputStream in = info.inputStream()) {
            content = in.readAllBytes();
        }

        Map<String, Object> result = new HashMap<>();
        result.put("fileName", info.fileName());
        result.put("fileSize", info.fileSize());
        result.put("contentBase64", Base64.getEncoder().encodeToString(content));
        return result;
    }

    private void requireInstructor(User user) {
        if (user.getRole() != UserRole.INSTRUCTOR || !user.isActive()) {
            throw new SecurityException("Instructor access required.");
        }
    }

    private String text(Map<String, Object> payload, String key) {
        Object value = payload.get(key);
        if (value == null || value.toString().isBlank()) {
            throw new IllegalArgumentException("Missing field: " + key);
        }
        return value.toString();
    }

}