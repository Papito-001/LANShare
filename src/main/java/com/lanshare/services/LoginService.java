package com.lanshare.services;

import com.lanshare.models.UserRole;
import com.lanshare.network.NetworkMessage;

import java.io.IOException;

public class LoginService {

    private final ClientRequestService requestService;

    public LoginService(ClientRequestService requestService) {
        this.requestService = requestService;
    }

    public LoginResult login(String username, char[] password)
            throws IOException {

        NetworkMessage response =
                requestService.login(username, password);

        if (!response.isSuccessful()) {
            return new LoginResult(false, response.getMessage(), null, null, null);
        }

        String userId = (String) response.get("userId");
        String fullName = (String) response.get("fullName");
        UserRole role = UserRole.valueOf((String) response.get("role"));

        return new LoginResult(
                true,
                response.getMessage(),
                userId,
                fullName,
                role
        );
    }

    public record LoginResult(
            boolean successful,
            String message,
            String userId,
            String fullName,
            UserRole role) {
    }
}