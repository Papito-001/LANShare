package com.lanshare.services;
import java.util.*;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.lanshare.models.ClassroomMaterial;
import java.io.*;
import java.nio.file.Files;
import com.lanshare.ui.*;

public class ClientMaterialService {

    public interface Transport {
        Object send(String messageType, Map<String, Object> payload) throws Exception;
    }

    public static final String GET_MATERIALS = "GET_MATERIALS";
    public static final String UPLOAD_MATERIAL = "UPLOAD_MATERIAL";
    public static final String DELETE_MATERIAL = "DELETE_MATERIAL";
    public static final String DOWNLOAD_MATERIAL = "DOWNLOAD_MATERIAL";

    private final Transport transport;
    private final String classroomId;
    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public ClientMaterialService(Transport transport, String classroomId) {
        this.transport = transport;
        this.classroomId = classroomId;
    }

    public List<ClassroomMaterial> list() throws Exception {
        Map<String, Object> payload = new HashMap<>();
        payload.put("classroomId", classroomId);
        Object result = transport.send(GET_MATERIALS, payload);

        if (result instanceof Map<?, ?> map) {
            Object inner = map.get("materials");
            result = inner != null ? inner : map.get("result");
        }
        if (result == null) {
            return new ArrayList<>();
        }

        List<Map<String, Object>> rows = mapper.convertValue(
                result, new TypeReference<List<Map<String, Object>>>() {
                });

        List<ClassroomMaterial> materials = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            long size = row.get("fileSize") instanceof Number n ? n.longValue() : 0L;
            materials.add(new ClassroomMaterial(
                    text(row, "materialId"),
                    text(row, "classroomId"),
                    text(row, "instructorId"),
                    text(row, "fileName"),
                    "",
                    size,
                    text(row, "title"),
                    text(row, "description")
            ));
        }
        return materials;
    }

    private static String text(Map<String, Object> row, String key) {
        Object value = row.get(key);
        return value == null ? "" : value.toString();
    }

    public void upload(File file, String title) throws Exception {
        byte[] bytes = Files.readAllBytes(file.toPath());
        Map<String, Object> payload = new HashMap<>();
        payload.put("classroomId", classroomId);
        payload.put("title", title);
        payload.put("fileName", file.getName());
        payload.put("contentBase64", Base64.getEncoder().encodeToString(bytes));
        transport.send(UPLOAD_MATERIAL, payload);
    }

    public void delete(String materialId) throws Exception {
        Map<String, Object> payload = new HashMap<>();
        payload.put("classroomId", classroomId);
        payload.put("materialId", materialId);
        transport.send(DELETE_MATERIAL, payload);
    }

    public void download(String materialId, File destination) throws Exception {
        Map<String, Object> payload = new HashMap<>();
        payload.put("classroomId", classroomId);
        payload.put("materialId", materialId);
        Object result = transport.send(DOWNLOAD_MATERIAL, payload);

        Map<String, Object> data = mapper.convertValue(result, new TypeReference<Map<String, Object>>() {
        });
        Object encoded = data == null ? null : data.get("contentBase64");
        if (encoded == null) {
            throw new IOException("Server returned no file content.");
        }
        byte[] bytes = Base64.getDecoder().decode(encoded.toString());
        Files.write(destination.toPath(), bytes);
    }

    public MaterialsPanel instructorPanel() {
        return MaterialsTabs.forInstructor(this::list, this::upload, this::delete, this::download);
    }

    public MaterialsPanel studentPanel() {
        return MaterialsTabs.forStudent(this::list, this::download);
    }

}