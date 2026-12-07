
package com.lanshare.network;

import com.lanshare.models.User;
import com.lanshare.services.AuthenticationService;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class ClientHandler implements Runnable {

    private final ClientConnection connection;
    private final AuthenticationService authenticationService;
    private final RequestDispatcher requestDispatcher;

    private User authenticatedUser;

    public ClientHandler(
            ClientConnection connection,
            AuthenticationService authenticationService,
            RequestDispatcher requestDispatcher) {

        this.connection = connection;
        this.authenticationService = authenticationService;
        this.requestDispatcher = requestDispatcher;
    }

    @Override
    public void run() {
        try {
            while (connection.isConnected()) {
                NetworkMessage request = connection.receive();
                handleRequest(request);
            }

        } catch (IOException exception) {
            System.out.println(
                    "Client disconnected: " + connection.getRemoteAddress()
            );

        } finally {
            authenticatedUser = null;
            connection.close();
        }
    }

    private void handleRequest(NetworkMessage request)
            throws IOException {

        switch (request.getType()) {

            case PING -> handlePing(request);

            case LOGIN -> handleLogin(request);

            case LOGOUT -> handleLogout(request);

            default -> {
                if (authenticatedUser == null) {
                    connection.send(NetworkMessage.error(
                            request.getRequestId(),
                            "Please log in first."
                    ));
                } else {
                    User current = authenticationService.refresh(authenticatedUser);

                    if (current == null) {
                        authenticatedUser = null;

                        connection.send(NetworkMessage.error(
                                request.getRequestId(),
                                "Your account is no longer active. Please log in again."
                        ));
                    } else {
                        authenticatedUser = current;

                        connection.send(requestDispatcher.dispatch(
                                request,
                                authenticatedUser
                        ));
                    }
                }
            }
        }
    }

    private void handlePing(NetworkMessage request)
            throws IOException {

        Map<String, Object> response = new HashMap<>();
        response.put("status", "online");

        connection.send(NetworkMessage.success(
                request.getRequestId(),
                MessageType.SUCCESS,
                response,
                "Server is online."
        ));
    }

    private void handleLogin(NetworkMessage request)
            throws IOException {

        if (authenticatedUser != null) {
            connection.send(NetworkMessage.error(
                    request.getRequestId(),
                    "You are already logged in."
            ));
            return;
        }

        Object usernameValue = request.get("username");
        Object passwordValue = request.get("password");

        if (!(usernameValue instanceof String username)
                || !(passwordValue instanceof String password)) {

            connection.send(NetworkMessage.error(
                    request.getRequestId(),
                    "Invalid login details."
            ));
            return;
        }

        char[] passwordChars = password.toCharArray();

        User user;

        try {
            user = authenticationService.authenticate(
                    username,
                    passwordChars
            );
        } finally {
            Arrays.fill(passwordChars, '\0');
        }

        if (user == null) {
            connection.send(NetworkMessage.error(
                    request.getRequestId(),
                    "Invalid username or password."
            ));
            return;
        }

        authenticatedUser = user;

        Map<String, Object> response = new HashMap<>();
        response.put("userId", user.getUserId());
        response.put("fullName", user.getFullName());
        response.put("username", user.getUsername());
        response.put("role", user.getRole().name());

        connection.send(NetworkMessage.success(
                request.getRequestId(),
                MessageType.SUCCESS,
                response,
                "Login successful."
        ));
    }

    private void handleLogout(NetworkMessage request)
            throws IOException {

        authenticatedUser = null;

        connection.send(NetworkMessage.success(
                request.getRequestId(),
                MessageType.SUCCESS,
                Map.of(),
                "Logged out successfully."
        ));
    }

    public User getAuthenticatedUser() {
        return authenticatedUser;
    }
}
