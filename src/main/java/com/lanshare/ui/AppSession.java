package com.lanshare.ui;

import com.lanshare.models.UserRole;
import com.lanshare.network.ClientSessionManager;
import com.lanshare.network.MessageType;
import com.lanshare.network.NetworkMessage;
import com.lanshare.services.ClientRequestService;
import com.lanshare.services.LoginService;

import javax.swing.JOptionPane;
import java.awt.Component;
import java.io.IOException;
import java.util.Map;
import java.util.function.Consumer;

public final class AppSession {

    private final ClientSessionManager sessionManager;
    private final ClientRequestService requestService;
    private final LoginService.LoginResult user;

    public AppSession(
            ClientSessionManager sessionManager,
            ClientRequestService requestService,
            LoginService.LoginResult user) {

        this.sessionManager = sessionManager;
        this.requestService = requestService;
        this.user = user;
    }

    public String getUserId() {
        return user.userId();
    }

    public String getFullName() {
        return user.fullName();
    }

    public UserRole getRole() {
        return user.role();
    }

    public ClientRequestService getRequestService() {return requestService;}

    // Sends a request in the background. On success, onSuccess runs on the
    // Swing thread. Failures are shown to the user in a dialog.
    public void request(
            Component parent,
            MessageType type,
            Map<String, Object> payload,
            Consumer<NetworkMessage> onSuccess) {

        Async.run(
                () -> requestService.send(type, payload),
                response -> {
                    if (response.isSuccessful()) {
                        onSuccess.accept(response);
                    } else {
                        JOptionPane.showMessageDialog(
                                parent,
                                response.getMessage(),
                                "Request failed",
                                JOptionPane.WARNING_MESSAGE);
                    }
                },
                error -> JOptionPane.showMessageDialog(
                        parent,
                        "Connection problem: " + error.getMessage(),
                        "Network error",
                        JOptionPane.ERROR_MESSAGE)
        );
    }

    // Logs out and disconnects. Call from a background thread.
    public void close() {
        try {
            requestService.logout();
        } catch (IOException ignored) {
        }
        sessionManager.disconnect();
    }

    public void disconnectQuietly() {
        sessionManager.disconnect();
    }

}