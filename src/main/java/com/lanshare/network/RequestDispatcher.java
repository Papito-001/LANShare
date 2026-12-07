
package com.lanshare.network;

import com.lanshare.models.User;
import com.lanshare.models.UserRole;
import com.lanshare.services.AdminService;
import com.lanshare.services.AssignmentService;
import com.lanshare.services.ClassroomMaterialService;
import com.lanshare.services.FileStorageService;
import com.lanshare.services.InstructorService;
import com.lanshare.services.MembershipService;
import com.lanshare.services.SessionService;
import com.lanshare.services.SubmissionDownloadService;
import com.lanshare.services.SubmissionService;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

public final class RequestDispatcher {

    private final AdminService adminService;
    private final InstructorService instructorService;
    private final MembershipService membershipService;
    private final SessionService sessionService;
    private final AssignmentService assignmentService;
    private final SubmissionService submissionService;
    private final SubmissionDownloadService submissionDownloadService;
    private final ClassroomMaterialService classroomMaterialService;
    private final MaterialDispatchAdapter materialAdapter = new MaterialDispatchAdapter();

    public RequestDispatcher(
            AdminService adminService,
            InstructorService instructorService,
            MembershipService membershipService,
            SessionService sessionService,
            AssignmentService assignmentService,
            SubmissionService submissionService,
            SubmissionDownloadService submissionDownloadService,
            ClassroomMaterialService classroomMaterialService) {

        this.adminService = adminService;
        this.instructorService = instructorService;
        this.membershipService = membershipService;
        this.sessionService = sessionService;
        this.assignmentService = assignmentService;
        this.submissionService = submissionService;
        this.submissionDownloadService = submissionDownloadService;
        this.classroomMaterialService = classroomMaterialService;
    }

    public NetworkMessage dispatch(
            NetworkMessage request,
            User authenticatedUser) {

        if (request == null || authenticatedUser == null) {
            return NetworkMessage.error(
                    request == null ? null : request.getRequestId(),
                    "Invalid request or unauthenticated user."
            );
        }


        try {
            if (materialAdapter.canHandle(request)) {
                Map<String, Object> result = materialAdapter.handle(authenticatedUser, request);
                return NetworkMessage.success(
                        request.getRequestId(),
                        request.getType(),
                        result,
                        "OK"
                );
            }
            Map<String, Object> result = new LinkedHashMap<>();

            switch (request.getType()) {

                // -------------------------------------------------
                // ADMIN OPERATIONS
                // -------------------------------------------------

                case CREATE_USER -> {
                    requireRole(authenticatedUser, UserRole.ADMIN);

                    User user = adminService.createUser(
                            UserRole.ADMIN,
                            requiredString(request, "fullName"),
                            requiredString(request, "username"),
                            requiredString(request, "password").toCharArray(),
                            roleFrom(request, "role")
                    );

                    result.put("user", user);
                }

                case GET_USERS -> {
                    requireRole(authenticatedUser, UserRole.ADMIN);

                    String role = optionalString(request, "role");

                    result.put(
                            "users",
                            role == null
                                    ? adminService.getAllUsers(UserRole.ADMIN)
                                    : adminService.getUsersByRole(
                                    UserRole.ADMIN,
                                    UserRole.valueOf(role.toUpperCase())
                            )
                    );
                }

                case UPDATE_USER -> {
                    requireRole(authenticatedUser, UserRole.ADMIN);

                    adminService.updateUser(
                            UserRole.ADMIN,
                            requiredString(request, "userId"),
                            requiredString(request, "fullName"),
                            requiredString(request, "username")
                    );
                }

                case RESET_PASSWORD -> {
                    requireRole(authenticatedUser, UserRole.ADMIN);

                    adminService.resetPassword(
                            UserRole.ADMIN,
                            requiredString(request, "userId"),
                            requiredString(request, "newPassword").toCharArray()
                    );
                }

                case SET_USER_STATUS -> {
                    requireRole(authenticatedUser, UserRole.ADMIN);

                    adminService.setUserActiveStatus(
                            UserRole.ADMIN,
                            requiredString(request, "userId"),
                            requiredBoolean(request, "active")
                    );
                }

                // -------------------------------------------------
                // CLASSROOM OPERATIONS
                // -------------------------------------------------

                case CREATE_CLASSROOM -> {
                    requireRole(authenticatedUser, UserRole.INSTRUCTOR);

                    result.put(
                            "classroom",
                            instructorService.createClassroom(
                                    authenticatedUser,
                                    requiredString(request, "name"),
                                    optionalString(request, "description")
                            )
                    );
                }

                case GET_CLASSROOMS -> {
                    if (authenticatedUser.getRole() == UserRole.INSTRUCTOR) {
                        result.put(
                                "classrooms",
                                instructorService.getMyClassrooms(authenticatedUser)
                        );
                    } else if (authenticatedUser.getRole() == UserRole.STUDENT) {
                        result.put(
                                "classrooms",
                                membershipService.getMyClassrooms(authenticatedUser)
                        );
                    } else {
                        throw new SecurityException(
                                "This operation is not available to administrators."
                        );
                    }
                }

                case JOIN_CLASSROOM -> {
                    requireRole(authenticatedUser, UserRole.STUDENT);

                    result.put(
                            "membership",
                            membershipService.joinClassroom(
                                    authenticatedUser,
                                    requiredString(request, "joinCode")
                            )
                    );
                }

                case GET_CLASSROOM_MEMBERS -> {
                    requireRole(authenticatedUser, UserRole.INSTRUCTOR);

                    result.put(
                            "members",
                            membershipService.getClassroomStudents(
                                    authenticatedUser,
                                    requiredString(request, "classroomId")
                            )
                    );
                }

                case REMOVE_CLASSROOM_MEMBER -> {
                    requireRole(authenticatedUser, UserRole.INSTRUCTOR);

                    membershipService.removeStudent(
                            authenticatedUser,
                            requiredString(request, "classroomId"),
                            requiredString(request, "studentId")
                    );
                }

                // -------------------------------------------------
                // SESSION OPERATIONS
                // -------------------------------------------------

                case CREATE_SESSION -> {
                    requireRole(authenticatedUser, UserRole.INSTRUCTOR);

                    result.put(
                            "session",
                            sessionService.createSession(
                                    authenticatedUser,
                                    requiredString(request, "classroomId")
                            )
                    );
                }

                case START_SESSION -> {
                    requireRole(authenticatedUser, UserRole.INSTRUCTOR);

                    sessionService.startSession(
                            authenticatedUser,
                            requiredString(request, "sessionId")
                    );
                }

                case END_SESSION -> {
                    requireRole(authenticatedUser, UserRole.INSTRUCTOR);

                    sessionService.endSession(
                            authenticatedUser,
                            requiredString(request, "sessionId")
                    );
                }

                case GET_ACTIVE_SESSION -> {
                    requireRole(authenticatedUser, UserRole.STUDENT);

                    result.put(
                            "session",
                            sessionService.getActiveSession(
                                    authenticatedUser,
                                    requiredString(request, "classroomId")
                            )
                    );
                }

                case GET_SESSIONS -> {
                    requireRole(authenticatedUser, UserRole.INSTRUCTOR);

                    result.put(
                            "sessions",
                            sessionService.getClassroomSessions(
                                    authenticatedUser,
                                    requiredString(request, "classroomId")
                            )
                    );
                }

                case JOIN_SESSION -> {
                    requireRole(authenticatedUser, UserRole.STUDENT);

                    result.put(
                            "session",
                            sessionService.joinSession(
                                    authenticatedUser,
                                    requiredString(request, "sessionCode")
                            )
                    );
                }

                // -------------------------------------------------
                // ASSIGNMENT OPERATIONS
                // -------------------------------------------------

                case CREATE_ASSIGNMENT -> {
                    requireRole(authenticatedUser, UserRole.INSTRUCTOR);

                    String deadline = optionalString(request, "deadline");

                    result.put(
                            "assignment",
                            assignmentService.createAssignment(
                                    authenticatedUser,
                                    requiredString(request, "classroomId"),
                                    requiredString(request, "title"),
                                    optionalString(request, "instructions"),
                                    deadline == null ? null : Instant.parse(deadline),
                                    optionalString(request, "attachmentPath"),
                                    optionalLong(request, "maxSubmissionSize", 0L)
                            )
                    );
                }

                case GET_ASSIGNMENTS -> {
                    String classroomId = requiredString(request, "classroomId");

                    if (authenticatedUser.getRole() == UserRole.INSTRUCTOR) {
                        result.put(
                                "assignments",
                                assignmentService.getClassroomAssignments(
                                        authenticatedUser,
                                        classroomId
                                )
                        );
                    } else if (authenticatedUser.getRole() == UserRole.STUDENT) {
                        result.put(
                                "assignments",
                                assignmentService.getPublishedAssignments(
                                        authenticatedUser,
                                        classroomId
                                )
                        );
                    } else {
                        throw new SecurityException(
                                "Administrators cannot access classroom assignments through this operation."
                        );
                    }
                }

                case UPDATE_ASSIGNMENT -> {
                    requireRole(authenticatedUser, UserRole.INSTRUCTOR);

                    String deadline = optionalString(request, "deadline");

                    result.put(
                            "assignment",
                            assignmentService.updateAssignment(
                                    authenticatedUser,
                                    requiredString(request, "assignmentId"),
                                    requiredString(request, "title"),
                                    optionalString(request, "instructions"),
                                    deadline == null ? null : Instant.parse(deadline),
                                    optionalString(request, "attachmentPath"),
                                    optionalLong(request, "maxSubmissionSize", 0L)
                            )
                    );
                }

                case PUBLISH_ASSIGNMENT -> {
                    requireRole(authenticatedUser, UserRole.INSTRUCTOR);

                    assignmentService.publishAssignment(
                            authenticatedUser,
                            requiredString(request, "assignmentId")
                    );
                }

                case CLOSE_ASSIGNMENT -> {
                    requireRole(authenticatedUser, UserRole.INSTRUCTOR);

                    assignmentService.closeAssignment(
                            authenticatedUser,
                            requiredString(request, "assignmentId")
                    );
                }

                // -------------------------------------------------
                // SUBMISSION OPERATIONS
                // -------------------------------------------------

                case GET_MY_SUBMISSIONS -> {
                    requireRole(authenticatedUser, UserRole.STUDENT);

                    result.put(
                            "submissions",
                            submissionService.getMySubmissions(authenticatedUser)
                    );
                }

                case GET_ASSIGNMENT_SUBMISSIONS -> {
                    requireRole(authenticatedUser, UserRole.INSTRUCTOR);

                    result.put(
                            "submissions",
                            submissionService.getAssignmentSubmissionsWithNames(
                                    authenticatedUser,
                                    requiredString(request, "assignmentId")
                            )
                    );
                }

                case REVIEW_SUBMISSION -> {
                    requireRole(authenticatedUser, UserRole.INSTRUCTOR);

                    result.put(
                            "submission",
                            submissionService.reviewSubmission(
                                    authenticatedUser,
                                    requiredString(request, "submissionId"),
                                    optionalString(request, "feedback")
                            )
                    );
                }

                // -------------------------------------------------
                // CLASSROOM MATERIAL OPERATIONS
                // -------------------------------------------------

                case GET_CLASSROOM_MATERIALS -> {
                    String classroomId = requiredString(request, "classroomId");

                    if (authenticatedUser.getRole() == UserRole.INSTRUCTOR) {
                        result.put(
                                "materials",
                                classroomMaterialService.getInstructorMaterials(
                                        authenticatedUser,
                                        classroomId
                                )
                        );
                    } else if (authenticatedUser.getRole() == UserRole.STUDENT) {
                        result.put(
                                "materials",
                                classroomMaterialService.getClassroomMaterials(
                                        authenticatedUser,
                                        classroomId
                                )
                        );
                    } else {
                        throw new SecurityException(
                                "Administrators cannot access classroom materials through this operation."
                        );
                    }
                }

                case UPDATE_MATERIAL -> {
                    requireRole(authenticatedUser, UserRole.INSTRUCTOR);

                    result.put(
                            "material",
                            classroomMaterialService.updateMaterialDetails(
                                    authenticatedUser,
                                    requiredString(request, "materialId"),
                                    requiredString(request, "title"),
                                    optionalString(request, "description")
                            )
                    );
                }

                case REMOVE_MATERIAL -> {
                    requireRole(authenticatedUser, UserRole.INSTRUCTOR);

                    classroomMaterialService.removeMaterial(
                            authenticatedUser,
                            requiredString(request, "materialId")
                    );
                }

                // -------------------------------------------------
                // FILE OPERATIONS
                // -------------------------------------------------

                case UPLOAD_MATERIAL -> {
                    requireRole(authenticatedUser, UserRole.INSTRUCTOR);

                    String encodedFile = requiredString(request, "fileData");
                    byte[] fileBytes = Base64.getDecoder().decode(encodedFile);

                    result.put(
                            "material",
                            classroomMaterialService.uploadMaterial(
                                    authenticatedUser,
                                    requiredString(request, "classroomId"),
                                    requiredString(request, "title"),
                                    optionalString(request, "description"),
                                    requiredString(request, "fileName"),
                                    new ByteArrayInputStream(fileBytes),
                                    fileBytes.length
                            )
                    );
                }

                case DOWNLOAD_MATERIAL -> {
                    try (FileStorageService.StoredFileInfo file =
                                 classroomMaterialService.downloadMaterial(
                                         authenticatedUser,
                                         requiredString(request, "materialId")
                                 )) {

                        result.put("fileName", file.fileName());
                        result.put("fileSize", file.fileSize());
                        result.put(
                                "fileData",
                                Base64.getEncoder().encodeToString(
                                        file.inputStream().readAllBytes()
                                )
                        );
                    }
                }

                case DOWNLOAD_SUBMISSION -> {
                    try (SubmissionDownloadService.DownloadedFile file =
                                 submissionDownloadService.downloadSubmission(
                                         authenticatedUser,
                                         requiredString(request, "submissionId")
                                 )) {

                        result.put("fileName", file.fileName());
                        result.put("fileSize", file.fileSize());
                        result.put(
                                "fileData",
                                Base64.getEncoder().encodeToString(
                                        file.inputStream().readAllBytes()
                                )
                        );
                    }
                }

                case SUBMIT_ASSIGNMENT -> {
                    requireRole(authenticatedUser, UserRole.STUDENT);

                    byte[] fileBytes = Base64.getDecoder().decode(
                            requiredString(request, "fileData")
                    );

                    result.put(
                            "submission",
                            submissionService.submitAssignmentFile(
                                    authenticatedUser,
                                    requiredString(request, "assignmentId"),
                                    requiredString(request, "fileName"),
                                    new ByteArrayInputStream(fileBytes)
                            )
                    );
                }

                default -> throw new UnsupportedOperationException(
                        "Unsupported request type: " + request.getType()
                );
            }

            return new NetworkMessage(
                    request.getRequestId(),
                    MessageType.SUCCESS,
                    result,
                    true,
                    "Request completed successfully."
            );

        } catch (Exception e) {
            String message = e.getMessage();

            if (message == null || message.isBlank()) {
                message = "The server could not complete the request.";
            }

            return NetworkMessage.error(
                    request.getRequestId(),
                    message
            );
        }
    }

    // ---------------------------------------------------------
    // VALIDATION HELPERS
    // ---------------------------------------------------------

    private void requireRole(User user, UserRole requiredRole) {
        if (user.getRole() != requiredRole) {
            throw new SecurityException(
                    "You do not have permission to perform this operation."
            );
        }
    }

    private String requiredString(
            NetworkMessage request,
            String key) {

        Object value = request.getPayload().get(key);

        if (!(value instanceof String text) || text.isBlank()) {
            throw new IllegalArgumentException(
                    "Missing or invalid field: " + key
            );
        }

        return text.trim();
    }

    private String optionalString(
            NetworkMessage request,
            String key) {

        Object value = request.getPayload().get(key);

        if (value == null) {
            return null;
        }

        if (!(value instanceof String text)) {
            throw new IllegalArgumentException(
                    "Invalid field: " + key
            );
        }

        return text.isBlank() ? null : text.trim();
    }

    private boolean requiredBoolean(
            NetworkMessage request,
            String key) {

        Object value = request.getPayload().get(key);

        if (!(value instanceof Boolean result)) {
            throw new IllegalArgumentException(
                    "Missing or invalid field: " + key
            );
        }

        return result;
    }

    private long optionalLong(
            NetworkMessage request,
            String key,
            long defaultValue) {

        Object value = request.getPayload().get(key);

        if (value == null) {
            return defaultValue;
        }

        if (value instanceof Number number) {
            return number.longValue();
        }

        throw new IllegalArgumentException(
                "Invalid numeric field: " + key
        );
    }

    private UserRole roleFrom(
            NetworkMessage request,
            String key) {

        try {
            return UserRole.valueOf(
                    requiredString(request, key).toUpperCase()
            );
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Invalid user role."
            );
        }
    }
}
