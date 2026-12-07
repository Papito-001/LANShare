
package com.lanshare.repositories;

import com.lanshare.database.MongoDBConnection;
import com.lanshare.models.ClassroomSession;
import com.lanshare.models.SessionStatus;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class SessionRepository {

    private final MongoCollection<Document> collection;

    public SessionRepository() {
        collection = MongoDBConnection.getDatabase()
                .getCollection("sessions");
    }

    public void create(ClassroomSession session) {

        Document document = new Document("_id", session.getSessionId())
                .append("classroomId", session.getClassroomId())
                .append("instructorId", session.getInstructorId())
                .append("sessionCode", session.getSessionCode())
                .append("createdAt", session.getCreatedAt().toEpochMilli())
                .append("startedAt", null)
                .append("endedAt", null)
                .append("status", session.getStatus().name());

        collection.insertOne(document);
    }

    public ClassroomSession findById(String sessionId) {
        Document document = collection.find(
                Filters.eq("_id", sessionId)
        ).first();

        return document == null ? null : toSession(document);
    }

    public ClassroomSession findBySessionCode(String sessionCode) {
        Document document = collection.find(
                Filters.eq("sessionCode", sessionCode)
        ).first();

        return document == null ? null : toSession(document);
    }

    public List<ClassroomSession> findByClassroom(String classroomId) {

        List<ClassroomSession> sessions = new ArrayList<>();

        for (Document document : collection.find(
                Filters.eq("classroomId", classroomId))) {

            sessions.add(toSession(document));
        }

        return sessions;
    }

    public ClassroomSession findActiveByClassroom(String classroomId) {

        Document document = collection.find(
                Filters.and(
                        Filters.eq("classroomId", classroomId),
                        Filters.eq("status", SessionStatus.ACTIVE.name())
                )
        ).first();

        return document == null ? null : toSession(document);
    }

    public void update(ClassroomSession session) {

        Document document = new Document("_id", session.getSessionId())
                .append("classroomId", session.getClassroomId())
                .append("instructorId", session.getInstructorId())
                .append("sessionCode", session.getSessionCode())
                .append("createdAt", session.getCreatedAt().toEpochMilli())
                .append("startedAt", toMillis(session.getStartedAt()))
                .append("endedAt", toMillis(session.getEndedAt()))
                .append("status", session.getStatus().name());

        collection.replaceOne(
                Filters.eq("_id", session.getSessionId()),
                document
        );
    }

    private ClassroomSession toSession(Document document) {

        Number createdAt = document.get("createdAt", Number.class);
        Number startedAt = document.get("startedAt", Number.class);
        Number endedAt = document.get("endedAt", Number.class);

        return new ClassroomSession(
                document.getString("_id"),
                document.getString("classroomId"),
                document.getString("instructorId"),
                document.getString("sessionCode"),
                Instant.ofEpochMilli(createdAt.longValue()),
                startedAt == null ? null :
                        Instant.ofEpochMilli(startedAt.longValue()),
                endedAt == null ? null :
                        Instant.ofEpochMilli(endedAt.longValue()),
                SessionStatus.valueOf(document.getString("status"))
        );
    }

    private Long toMillis(Instant instant) {
        return instant == null ? null : instant.toEpochMilli();
    }
}
