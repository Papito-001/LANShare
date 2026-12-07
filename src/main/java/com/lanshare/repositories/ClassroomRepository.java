
package com.lanshare.repositories;

import com.lanshare.database.MongoDBConnection;
import com.lanshare.models.Classroom;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class ClassroomRepository {

    private final MongoCollection<Document> classrooms;

    public ClassroomRepository() {
        this.classrooms = MongoDBConnection.getDatabase()
                .getCollection("classrooms");
    }

    public void create(Classroom classroom) {
        Document document = new Document("_id", classroom.getClassroomId())
                .append("instructorId", classroom.getInstructorId())
                .append("name", classroom.getName())
                .append("description", classroom.getDescription())
                .append("createdAt", classroom.getCreatedAt().toEpochMilli())
                .append("joinCode", classroom.getJoinCode())
                .append("active", classroom.isActive());

        classrooms.insertOne(document);
    }

    public Classroom findById(String classroomId) {
        Document document = classrooms.find(
                Filters.eq("_id", classroomId)
        ).first();

        return document == null ? null : toClassroom(document);
    }

    public List<Classroom> findByInstructorId(String instructorId) {
        List<Classroom> result = new ArrayList<>();

        for (Document document : classrooms.find(
                Filters.eq("instructorId", instructorId)
        )) {
            result.add(toClassroom(document));
        }

        return result;
    }

    public List<Classroom> findActiveByInstructorId(String instructorId) {
        List<Classroom> result = new ArrayList<>();

        for (Document document : classrooms.find(
                Filters.and(
                        Filters.eq("instructorId", instructorId),
                        Filters.eq("active", true)
                )
        )) {
            result.add(toClassroom(document));
        }

        return result;
    }

    public List<Classroom> findAll() {
        List<Classroom> result = new ArrayList<>();

        for (Document document : classrooms.find()) {
            result.add(toClassroom(document));
        }

        return result;
    }

    public void update(Classroom classroom) {
        Document updated = new Document("_id", classroom.getClassroomId())
                .append("instructorId", classroom.getInstructorId())
                .append("name", classroom.getName())
                .append("description", classroom.getDescription())
                .append("createdAt", classroom.getCreatedAt().toEpochMilli())
                .append("joinCode", classroom.getJoinCode())
                .append("active", classroom.isActive());

        classrooms.replaceOne(
                Filters.eq("_id", classroom.getClassroomId()),
                updated
        );
    }

    public void updateActiveStatus(String classroomId, boolean active) {
        classrooms.updateOne(
                Filters.eq("_id", classroomId),
                new Document("$set", new Document("active", active))
        );
    }

    public boolean exists(String classroomId) {
        return classrooms.find(
                Filters.eq("_id", classroomId)
        ).first() != null;
    }

    public long countByInstructorId(String instructorId) {
        return classrooms.countDocuments(
                Filters.eq("instructorId", instructorId)
        );
    }

    private Classroom toClassroom(Document document) {
        Number createdAt = document.get("createdAt", Number.class);

        return new Classroom(
                document.getString("_id"),
                document.getString("instructorId"),
                document.getString("name"),
                document.getString("description"),
                document.getString("joinCode"),
                Instant.ofEpochMilli(createdAt.longValue()),
                document.getBoolean("active", true)
        );
    }

    public Classroom findByJoinCode(String joinCode) {
        Document document = classrooms.find(
                Filters.eq("joinCode", joinCode)
        ).first();

        return document == null ? null : toClassroom(document);
    }
}
