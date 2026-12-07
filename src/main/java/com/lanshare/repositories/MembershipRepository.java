
package com.lanshare.repositories;

import com.lanshare.database.MongoDBConnection;
import com.lanshare.models.ClassroomMembership;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class MembershipRepository {

    private final MongoCollection<Document> memberships;

    public MembershipRepository() {
        this.memberships = MongoDBConnection.getDatabase()
                .getCollection("memberships");
    }

    public void create(ClassroomMembership membership) {
        Document document = new Document("_id", membership.getMembershipId())
                .append("classroomId", membership.getClassroomId())
                .append("studentId", membership.getStudentId())
                .append("joinedAt", membership.getJoinedAt().toEpochMilli())
                .append("active", membership.isActive());

        memberships.insertOne(document);
    }

    public ClassroomMembership findById(String membershipId) {
        Document document = memberships.find(
                Filters.eq("_id", membershipId)
        ).first();

        return document == null ? null : toMembership(document);
    }

    public ClassroomMembership findByClassroomAndStudent(
            String classroomId,
            String studentId
    ) {
        Document document = memberships.find(
                Filters.and(
                        Filters.eq("classroomId", classroomId),
                        Filters.eq("studentId", studentId)
                )
        ).first();

        return document == null ? null : toMembership(document);
    }

    public List<ClassroomMembership> findByClassroom(String classroomId) {
        List<ClassroomMembership> result = new ArrayList<>();

        for (Document document : memberships.find(
                Filters.eq("classroomId", classroomId)
        )) {
            result.add(toMembership(document));
        }

        return result;
    }

    public List<ClassroomMembership> findActiveByClassroom(
            String classroomId
    ) {
        List<ClassroomMembership> result = new ArrayList<>();

        for (Document document : memberships.find(
                Filters.and(
                        Filters.eq("classroomId", classroomId),
                        Filters.eq("active", true)
                )
        )) {
            result.add(toMembership(document));
        }

        return result;
    }

    public List<ClassroomMembership> findByStudent(String studentId) {
        List<ClassroomMembership> result = new ArrayList<>();

        for (Document document : memberships.find(
                Filters.eq("studentId", studentId)
        )) {
            result.add(toMembership(document));
        }

        return result;
    }

    public void updateActiveStatus(
            String membershipId,
            boolean active
    ) {
        memberships.updateOne(
                Filters.eq("_id", membershipId),
                new Document("$set", new Document("active", active))
        );
    }

    public long countActiveByClassroom(String classroomId) {
        return memberships.countDocuments(
                Filters.and(
                        Filters.eq("classroomId", classroomId),
                        Filters.eq("active", true)
                )
        );
    }

    private ClassroomMembership toMembership(Document document) {
        Number joinedAt = document.get("joinedAt", Number.class);

        return new ClassroomMembership(
                document.getString("_id"),
                document.getString("classroomId"),
                document.getString("studentId"),
                Instant.ofEpochMilli(joinedAt.longValue()),
                document.getBoolean("active", true)
        );
    }
}
