package com.lanshare;

import com.lanshare.database.DatabaseInitializer;
import com.lanshare.database.MongoDBConnection;
import com.lanshare.models.UserRole;
import com.lanshare.network.ClassroomServer;
import com.lanshare.network.RequestDispatcher;
import com.lanshare.repositories.AssignmentRepository;
import com.lanshare.repositories.ClassroomMaterialRepository;
import com.lanshare.repositories.ClassroomRepository;
import com.lanshare.repositories.MembershipRepository;
import com.lanshare.repositories.SubmissionRepository;
import com.lanshare.repositories.UserRepository;
import com.lanshare.services.*;

import java.util.Scanner;

public final class ServerMain {

    private static final int PORT = 5003; // 5001 = file receiver, 5002 = discovery

    private ServerMain() { }

    public static void main(String[] args) throws Exception {

        DatabaseInitializer.initialize();

        UserRepository userRepository = new UserRepository();
        ClassroomRepository classroomRepository = new ClassroomRepository();
        MembershipRepository membershipRepository = new MembershipRepository();
        AssignmentRepository assignmentRepository = new AssignmentRepository();
        SubmissionRepository submissionRepository = new SubmissionRepository();
        ClassroomMaterialRepository materialRepository = new ClassroomMaterialRepository();

        FileStorageService fileStorageService = new FileStorageService();

        AdminService adminService = new AdminService();
        InstructorService instructorService = new InstructorService();
        MembershipService membershipService = new MembershipService();
        SessionService sessionService = new SessionService();
        AssignmentService assignmentService = new AssignmentService();

        SubmissionService submissionService = new SubmissionService(
                submissionRepository, assignmentRepository,
                membershipRepository, fileStorageService, userRepository);

        SubmissionDownloadService downloadService = new SubmissionDownloadService(
                submissionRepository, assignmentRepository,
                membershipRepository, fileStorageService);

        ClassroomMaterialService materialService = new ClassroomMaterialService(
                materialRepository, classroomRepository,
                membershipRepository, fileStorageService);

        // First run only: create the initial administrator.
        if (adminService.getUserCount(UserRole.ADMIN) == 0) {
            Scanner scanner = new Scanner(System.in);
            System.out.println("No users exist. Create the first administrator.");
            System.out.print("Full name: ");
            String fullName = scanner.nextLine();
            System.out.print("Username: ");
            String username = scanner.nextLine();
            System.out.print("Password (min 8 chars): ");
            String password = scanner.nextLine();

            adminService.createUser(UserRole.ADMIN, fullName, username,
                    password.toCharArray(), UserRole.ADMIN);
            System.out.println("Administrator created.");
        }

        AuthenticationService authenticationService =
                new AuthenticationService(userRepository, new PasswordService());

        RequestDispatcher dispatcher = new RequestDispatcher(
                adminService, instructorService, membershipService,
                sessionService, assignmentService, submissionService,
                downloadService, materialService);

        ClassroomServer server =
                new ClassroomServer(PORT, authenticationService, dispatcher);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.stop();
            MongoDBConnection.close();
        }));

        server.start(); // blocks, accepting clients
    }
}