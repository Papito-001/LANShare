
package com.lanshare.repositories;

import com.lanshare.database.MongoDBConnection;
import com.lanshare.models.Assignment;
import com.lanshare.models.AssignmentStatus;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class AssignmentRepository {

    private final MongoCollection<Document> collection;

    public AssignmentRepository() {
        collection = MongoDBConnection.getDatabase()
                .getCollection("assignments");
    }

    public void create(Assignment assignment) {

        Document document = new Document(
                "_id", assignment.getAssignmentId()
        )
                .append("classroomId", assignment.getClassroomId())
                .append("instructorId", assignment.getInstructorId())
                .append("title", assignment.getTitle())
                .append("instructions", assignment.getInstructions())
                .append("deadline", assignment.getDeadline().toEpochMilli())
                .append("attachmentPath", assignment.getAttachmentPath())
                .append("maxSubmissionSize", assignment.getMaxSubmissionSize())
                .append("createdAt", assignment.getCreatedAt().toEpochMilli())
                .append("status", assignment.getStatus().name());

        collection.insertOne(document);
    }

    public Assignment findById(String assignmentId) {

        Document document = collection.find(
                Filters.eq("_id", assignmentId)
        ).first();

        return document == null ? null : toAssignment(document);
    }

    public List<Assignment> findByClassroom(String classroomId) {

        List<Assignment> assignments = new ArrayList<>();

        for (Document document : collection.find(
                Filters.eq("classroomId", classroomId))) {

            assignments.add(toAssignment(document));
        }

        return assignments;
    }

    public List<Assignment> findPublishedByClassroom(String classroomId) {

        List<Assignment> assignments = new ArrayList<>();

        for (Document document : collection.find(
                Filters.and(
                        Filters.eq("classroomId", classroomId),
                        Filters.eq("status", AssignmentStatus.PUBLISHED.name())
                ))) {

            assignments.add(toAssignment(document));
        }

        return assignments;
    }

    public List<Assignment> findStudentVisibleByClassroom(String classroomId) {

        List<Assignment> assignments = new ArrayList<>();

        for (Document document : collection.find(
                Filters.and(
                        Filters.eq("classroomId", classroomId),
                        Filters.in("status",
                                AssignmentStatus.PUBLISHED.name(),
                                AssignmentStatus.CLOSED.name())
                ))) {

            assignments.add(toAssignment(document));
        }

        return assignments;
    }

    public List<Assignment> findByInstructor(String instructorId) {

        List<Assignment> assignments = new ArrayList<>();

        for (Document document : collection.find(
                Filters.eq("instructorId", instructorId))) {

            assignments.add(toAssignment(document));
        }

        return assignments;
    }

    public void update(Assignment assignment) {

        Document document = new Document(
                "_id", assignment.getAssignmentId()
        )
                .append("classroomId", assignment.getClassroomId())
                .append("instructorId", assignment.getInstructorId())
                .append("title", assignment.getTitle())
                .append("instructions", assignment.getInstructions())
                .append("deadline", assignment.getDeadline().toEpochMilli())
                .append("attachmentPath", assignment.getAttachmentPath())
                .append("maxSubmissionSize", assignment.getMaxSubmissionSize())
                .append("createdAt", assignment.getCreatedAt().toEpochMilli())
                .append("status", assignment.getStatus().name());

        collection.replaceOne(
                Filters.eq("_id", assignment.getAssignmentId()),
                document
        );
    }

    private Assignment toAssignment(Document document) {

        Number deadline = document.get("deadline", Number.class);
        Number createdAt = document.get("createdAt", Number.class);
        Number maxSubmissionSize =
                document.get("maxSubmissionSize", Number.class);

        return new Assignment(
                document.getString("_id"),
                document.getString("classroomId"),
                document.getString("instructorId"),
                document.getString("title"),
                document.getString("instructions"),
                Instant.ofEpochMilli(deadline.longValue()),
                document.getString("attachmentPath"),
                maxSubmissionSize.longValue(),
                Instant.ofEpochMilli(createdAt.longValue()),
                AssignmentStatus.valueOf(document.getString("status"))
        );
    }
}
