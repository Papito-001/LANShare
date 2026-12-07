
package com.lanshare.database;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;

import org.bson.Document;

public final class DatabaseInitializer {

    private DatabaseInitializer() {
    }

    public static void initialize() {

        MongoDatabase database =
                MongoDBConnection.getDatabase();

        // Get collections
        MongoCollection<Document> users =
                database.getCollection("users");

        MongoCollection<Document> classrooms =
                database.getCollection("classrooms");

        MongoCollection<Document> memberships =
                database.getCollection("memberships");

        MongoCollection<Document> sessions =
                database.getCollection("sessions");

        MongoCollection<Document> assignments =
                database.getCollection("assignments");

        MongoCollection<Document> submissions =
                database.getCollection("submissions");

        // USER INDEXES
        users.createIndex(
                Indexes.ascending("username"),
                new IndexOptions().unique(true)
        );

        users.createIndex(
                Indexes.ascending("role")
        );

        // CLASSROOM INDEXES
        classrooms.createIndex(
                Indexes.ascending("instructorId")
        );

        classrooms.createIndex(
                Indexes.ascending("active")
        );

        classrooms.createIndex(
                Indexes.ascending("joinCode"),
                new IndexOptions().unique(true)
        );

        // MEMBERSHIP INDEXES
        memberships.createIndex(
                Indexes.compoundIndex(
                        Indexes.ascending("classroomId"),
                        Indexes.ascending("studentId")
                ),
                new IndexOptions().unique(true)
        );

        memberships.createIndex(
                Indexes.ascending("studentId")
        );

        // SESSION INDEXES
        sessions.createIndex(
                Indexes.ascending("sessionCode"),
                new IndexOptions().unique(true)
        );

        sessions.createIndex(
                Indexes.compoundIndex(
                        Indexes.ascending("classroomId"),
                        Indexes.ascending("status")
                )
        );

        // ASSIGNMENT INDEXES
        assignments.createIndex(
                Indexes.compoundIndex(
                        Indexes.ascending("classroomId"),
                        Indexes.ascending("status")
                )
        );

        assignments.createIndex(
                Indexes.ascending("deadline")
        );

        // SUBMISSION INDEXES
        submissions.createIndex(
                Indexes.compoundIndex(
                        Indexes.ascending("assignmentId"),
                        Indexes.ascending("studentId")
                ),
                new IndexOptions().unique(true)
        );

        submissions.createIndex(
                Indexes.ascending("studentId")
        );

        System.out.println(
                "LANShare Classroom database initialized successfully."
        );

        MongoCollection<Document> materials =
                database.getCollection("classroomMaterials");

        materials.createIndex(
                Indexes.ascending("classroomId")
        );

        materials.createIndex(
                Indexes.ascending("instructorId")
        );

        materials.createIndex(
                Indexes.compoundIndex(
                        Indexes.ascending("classroomId"),
                        Indexes.ascending("available")
                )
        );
    }
}
