
package com.lanshare.models;

import java.nio.charset.IllegalCharsetNameException;
import java.time.Instant;

public class ClassroomMembership {

    private final String membershipId;
    private final String classroomId;
    private final String studentId;
    private final Instant joinedAt;

    private boolean active;

    public ClassroomMembership(
            String membershipId,
            String classroomId,
            String studentId
    ) {
        this(membershipId, classroomId, studentId, Instant.now(), true);
    }

    public ClassroomMembership(
            String membershipId,
            String classroomId,
            String studentId,
            Instant joinedAt,
            boolean active
    ) {
        if (membershipId == null || membershipId.isBlank()
                || classroomId == null || classroomId.isBlank()
                || studentId == null || studentId.isBlank()
                || joinedAt == null) {
            throw new IllegalArgumentException("Invalid membership details.");
        }

        this.membershipId = membershipId;
        this.classroomId = classroomId;
        this.studentId = studentId;
        this.joinedAt = joinedAt;
        this.active = active;
    }

    public String getMembershipId() {
        return membershipId;
    }

    public String getClassroomId() {
        return classroomId;
    }

    public String getStudentId() {
        return studentId;
    }

    public Instant getJoinedAt() {
        return joinedAt;
    }

    public boolean isActive() {
        return active;
    }

    public void deactivate() {
        this.active = false;
    }

    public void reactivate() {
        this.active = true;
    }
}
