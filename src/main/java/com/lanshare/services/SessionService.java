
package com.lanshare.services;

import com.lanshare.models.*;
import com.lanshare.repositories.ClassroomRepository;
import com.lanshare.repositories.MembershipRepository;
import com.lanshare.repositories.SessionRepository;
import java.util.Comparator;
import java.util.List;

import java.security.SecureRandom;
import java.util.UUID;

public class SessionService {

    private final SessionRepository sessionRepository;
    private final ClassroomRepository classroomRepository;
    private final MembershipRepository membershipRepository;

    private static final String CODE_CHARACTERS =
            "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private static final SecureRandom RANDOM = new SecureRandom();

    public SessionService() {
        sessionRepository = new SessionRepository();
        classroomRepository = new ClassroomRepository();
        membershipRepository = new MembershipRepository();
    }

    public ClassroomSession createSession(User instructor,
                                          String classroomId) {

        requireInstructor(instructor);

        Classroom classroom = classroomRepository.findById(classroomId);

        if (classroom == null ||
                !classroom.isActive() ||
                !classroom.getInstructorId().equals(instructor.getUserId())) {
            throw new IllegalArgumentException(
                    "Classroom not found or access denied."
            );
        }

        if (sessionRepository.findActiveByClassroom(classroomId) != null) {
            throw new IllegalStateException(
                    "This classroom already has an active session."
            );
        }

        String sessionCode = generateSessionCode();

        ClassroomSession session = new ClassroomSession(
                UUID.randomUUID().toString(),
                classroomId,
                instructor.getUserId(),
                sessionCode
        );

        sessionRepository.create(session);

        return session;
    }
    public List<ClassroomSession> getClassroomSessions(
            User instructor, String classroomId) {

        requireInstructor(instructor);

        Classroom classroom = classroomRepository.findById(classroomId);

        if (classroom == null ||
                !classroom.getInstructorId().equals(instructor.getUserId())) {
            throw new IllegalArgumentException(
                    "Classroom not found or access denied.");
        }

        List<ClassroomSession> sessions =
                sessionRepository.findByClassroom(classroomId);

        sessions.sort(Comparator.comparing(
                ClassroomSession::getCreatedAt).reversed());

        return sessions;
    }

    public void startSession(User instructor, String sessionId) {

        requireInstructor(instructor);

        ClassroomSession session =
                sessionRepository.findById(sessionId);

        if (session == null ||
                !session.getInstructorId().equals(instructor.getUserId())) {
            throw new IllegalArgumentException(
                    "Session not found or access denied."
            );
        }

        if (sessionRepository.findActiveByClassroom(
                session.getClassroomId()) != null) {
            throw new IllegalStateException(
                    "Another session is already active."
            );
        }

        session.start();
        sessionRepository.update(session);
    }

    public void endSession(User instructor, String sessionId) {

        requireInstructor(instructor);

        ClassroomSession session =
                sessionRepository.findById(sessionId);

        if (session == null ||
                !session.getInstructorId().equals(instructor.getUserId())) {
            throw new IllegalArgumentException(
                    "Session not found or access denied."
            );
        }

        session.end();
        sessionRepository.update(session);
    }

    public ClassroomSession getActiveSession(User student,
                                             String classroomId) {

        requireStudent(student);

        ClassroomMembership membership =
                membershipRepository.findByClassroomAndStudent(
                        classroomId, student.getUserId()
                );

        if (membership == null || !membership.isActive()) {
            throw new IllegalArgumentException(
                    "You are not enrolled in this classroom."
            );
        }

        return sessionRepository.findActiveByClassroom(classroomId);
    }

    public ClassroomSession joinSession(User student,
                                        String sessionCode) {

        requireStudent(student);

        ClassroomSession session =
                sessionRepository.findBySessionCode(
                        sessionCode.trim().toUpperCase()
                );

        if (session == null || !session.isActive()) {
            throw new IllegalArgumentException(
                    "Session not found or is not active."
            );
        }

        ClassroomMembership membership =
                membershipRepository.findByClassroomAndStudent(
                        session.getClassroomId(),
                        student.getUserId()
                );

        if (membership == null || !membership.isActive()) {
            throw new IllegalArgumentException(
                    "You are not enrolled in this classroom."
            );
        }

        return session;
    }

    private String generateSessionCode() {

        StringBuilder code = new StringBuilder();

        for (int i = 0; i < 6; i++) {
            code.append(
                    CODE_CHARACTERS.charAt(
                            RANDOM.nextInt(CODE_CHARACTERS.length())
                    )
            );
        }

        return code.toString();
    }

    private void requireInstructor(User user) {

        if (user == null ||
                user.getRole() != UserRole.INSTRUCTOR ||
                !user.isActive()) {
            throw new SecurityException("Instructor access required.");
        }
    }

    private void requireStudent(User user) {

        if (user == null ||
                user.getRole() != UserRole.STUDENT ||
                !user.isActive()) {
            throw new SecurityException("Student access required.");
        }
    }
}
