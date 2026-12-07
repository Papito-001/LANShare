
package com.lanshare.models;

import java.time.Instant;
import java.util.Objects;

public class ClassroomSession {

    private final String sessionId;
    private final String classroomId;
    private final String instructorId;
    private final String sessionCode;
    private final Instant createdAt;

    private Instant startedAt;
    private Instant endedAt;
    private SessionStatus status;

    // Used when creating a new session
    public ClassroomSession(String sessionId, String classroomId,
                            String instructorId, String sessionCode) {

        this(sessionId, classroomId, instructorId, sessionCode,
                Instant.now(), null, null, SessionStatus.SCHEDULED);
    }

    // Used when restoring a session from MongoDB
    public ClassroomSession(String sessionId, String classroomId,
                            String instructorId, String sessionCode,
                            Instant createdAt, Instant startedAt,
                            Instant endedAt, SessionStatus status) {

        this.sessionId = Objects.requireNonNull(sessionId);
        this.classroomId = Objects.requireNonNull(classroomId);
        this.instructorId = Objects.requireNonNull(instructorId);
        this.sessionCode = Objects.requireNonNull(sessionCode);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.status = Objects.requireNonNull(status);
    }

    public void start() {
        if (status != SessionStatus.SCHEDULED) {
            throw new IllegalStateException("Session cannot be started.");
        }

        startedAt = Instant.now();
        status = SessionStatus.ACTIVE;
    }

    public void end() {
        if (status != SessionStatus.ACTIVE) {
            throw new IllegalStateException("Session is not active.");
        }

        endedAt = Instant.now();
        status = SessionStatus.ENDED;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getClassroomId() {
        return classroomId;
    }

    public String getInstructorId() {
        return instructorId;
    }

    public String getSessionCode() {
        return sessionCode;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getEndedAt() {
        return endedAt;
    }

    public SessionStatus getStatus() {
        return status;
    }

    public boolean isActive() {
        return status == SessionStatus.ACTIVE;
    }
}
