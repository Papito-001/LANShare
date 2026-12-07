
package com.lanshare.repositories;

import com.lanshare.database.MongoDBConnection;
import com.lanshare.models.ClassroomMaterial;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;

public class ClassroomMaterialRepository {

    private final MongoCollection<Document> collection;

    public ClassroomMaterialRepository() {
        this.collection = MongoDBConnection.getDatabase()
                .getCollection("classroomMaterials");
    }

    public void create(ClassroomMaterial material) {

        Document document = new Document("_id", material.getMaterialId())
                .append("classroomId", material.getClassroomId())
                .append("instructorId", material.getInstructorId())
                .append("fileName", material.getFileName())
                .append("filePath", material.getFilePath())
                .append("fileSize", material.getFileSize())
                .append("title", material.getTitle())
                .append("description", material.getDescription())
                .append("uploadedAt", material.getUploadedAt().toEpochMilli())
                .append("available", material.isAvailable());

        collection.insertOne(document);
    }

    public ClassroomMaterial findById(String materialId) {

        Document document = collection.find(
                Filters.eq("_id", materialId)
        ).first();

        return document == null ? null : toMaterial(document);
    }

    public List<ClassroomMaterial> findByClassroom(String classroomId) {

        List<ClassroomMaterial> materials = new ArrayList<>();

        for (Document document : collection.find(
                Filters.and(
                        Filters.eq("classroomId", classroomId),
                        Filters.eq("available", true)))) {

            materials.add(toMaterial(document));
        }

        return materials;
    }

    public List<ClassroomMaterial> findAvailableByClassroom(
            String classroomId) {

        List<ClassroomMaterial> materials = new ArrayList<>();

        for (Document document : collection.find(
                Filters.and(
                        Filters.eq("classroomId", classroomId),
                        Filters.eq("available", true)
                ))) {

            materials.add(toMaterial(document));
        }

        return materials;
    }

    public List<ClassroomMaterial> findByInstructor(String instructorId) {

        List<ClassroomMaterial> materials = new ArrayList<>();

        for (Document document : collection.find(
                Filters.eq("instructorId", instructorId))) {

            materials.add(toMaterial(document));
        }

        return materials;
    }

    public void update(ClassroomMaterial material) {

        Document document = new Document("_id", material.getMaterialId())
                .append("classroomId", material.getClassroomId())
                .append("instructorId", material.getInstructorId())
                .append("fileName", material.getFileName())
                .append("filePath", material.getFilePath())
                .append("fileSize", material.getFileSize())
                .append("title", material.getTitle())
                .append("description", material.getDescription())
                .append("uploadedAt", material.getUploadedAt().toEpochMilli())
                .append("available", material.isAvailable());

        collection.replaceOne(
                Filters.eq("_id", material.getMaterialId()),
                document,
                new ReplaceOptions().upsert(false)
        );
    }

    private ClassroomMaterial toMaterial(Document document) {

        return new ClassroomMaterial(
                document.getString("_id"),
                document.getString("classroomId"),
                document.getString("instructorId"),
                document.getString("fileName"),
                document.getString("filePath"),
                ((Number) document.get("fileSize")).longValue(),
                document.getString("title"),
                document.getString("description"),
                java.time.Instant.ofEpochMilli(
                        ((Number) document.get("uploadedAt")).longValue()
                ),
                document.getBoolean("available", true)
        );
    }
}
