
package com.lanshare.repositories;

import com.lanshare.database.MongoDBConnection;
import com.lanshare.models.Submission;
import com.lanshare.models.SubmissionStatus;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class SubmissionRepository {

    private final MongoCollection<Document> collection;

    public SubmissionRepository() {
        collection = MongoDBConnection.getDatabase()
                .getCollection("submissions");
    }

    public void create(Submission submission) {

        Document document = new Document(
                "_id", submission.getSubmissionId()
        )
                .append("assignmentId", submission.getAssignmentId())
                .append("studentId", submission.getStudentId())
                .append("fileName", submission.getFileName())
                .append("filePath", submission.getFilePath())
                .append("fileSize", submission.getFileSize())
                .append("submittedAt", submission.getSubmittedAt().toEpochMilli())
                .append("status", submission.getStatus().name())
                .append("feedback", submission.getFeedback())
                .append("reviewedBy", submission.getReviewedBy())
                .append("reviewedAt", submission.getReviewedAt() == null
                        ? null : submission.getReviewedAt().toEpochMilli());

        collection.insertOne(document);
    }

    public Submission findById(String submissionId) {

        Document document = collection.find(
                Filters.eq("_id", submissionId)
        ).first();

        return document == null ? null : toSubmission(document);
    }

    public Submission findByAssignmentAndStudent(
            String assignmentId, String studentId) {

        Document document = collection.find(
                Filters.and(
                        Filters.eq("assignmentId", assignmentId),
                        Filters.eq("studentId", studentId)
                )
        ).first();

        return document == null ? null : toSubmission(document);
    }

    public List<Submission> findByAssignment(String assignmentId) {

        List<Submission> submissions = new ArrayList<>();

        for (Document document : collection.find(
                Filters.eq("assignmentId", assignmentId))) {

            submissions.add(toSubmission(document));
        }

        return submissions;
    }

    public List<Submission> findByStudent(String studentId) {

        List<Submission> submissions = new ArrayList<>();

        for (Document document : collection.find(
                Filters.eq("studentId", studentId))) {

            submissions.add(toSubmission(document));
        }

        return submissions;
    }

    public List<Submission> findByStatus(
            String assignmentId, SubmissionStatus status) {

        List<Submission> submissions = new ArrayList<>();

        for (Document document : collection.find(
                Filters.and(
                        Filters.eq("assignmentId", assignmentId),
                        Filters.eq("status", status.name())
                ))) {

            submissions.add(toSubmission(document));
        }

        return submissions;
    }

    public void update(Submission submission) {

        Document document = new Document(
                "_id", submission.getSubmissionId()
        )
                .append("assignmentId", submission.getAssignmentId())
                .append("studentId", submission.getStudentId())
                .append("fileName", submission.getFileName())
                .append("filePath", submission.getFilePath())
                .append("fileSize", submission.getFileSize())
                .append("submittedAt", submission.getSubmittedAt().toEpochMilli())
                .append("status", submission.getStatus().name())
                .append("feedback", submission.getFeedback())
                .append("reviewedBy", submission.getReviewedBy())
                .append("reviewedAt", submission.getReviewedAt() == null
                        ? null : submission.getReviewedAt().toEpochMilli());

        collection.replaceOne(
                Filters.eq("_id", submission.getSubmissionId()),
                document
        );
    }

    public long countByAssignment(String assignmentId) {
        return collection.countDocuments(
                Filters.eq("assignmentId", assignmentId)
        );
    }


    private Submission toSubmission(Document document) {

        Number submittedAt =
                document.get("submittedAt", Number.class);

        Number fileSize =
                document.get("fileSize", Number.class);

        Number reviewedAt =
                document.get("reviewedAt", Number.class);

        return new Submission(
                document.getString("_id"),
                document.getString("assignmentId"),
                document.getString("studentId"),
                document.getString("fileName"),
                document.getString("filePath"),
                fileSize.longValue(),
                Instant.ofEpochMilli(submittedAt.longValue()),
                SubmissionStatus.valueOf(document.getString("status")),
                document.getString("feedback"),
                document.getString("reviewedBy"),
                reviewedAt == null
                        ? null
                        : Instant.ofEpochMilli(reviewedAt.longValue())
        );
    }

}
