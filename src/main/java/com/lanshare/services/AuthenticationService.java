
package com.lanshare.services;

import com.lanshare.models.User;
import com.lanshare.repositories.UserRepository;
import java.util.Arrays;

public class AuthenticationService {

    private final UserRepository userRepository;
    private final PasswordService passwordService;

    public AuthenticationService(
            UserRepository userRepository,
            PasswordService passwordService) {
        this.userRepository = userRepository;
        this.passwordService = passwordService;
    }

    public User refresh(User user) {
        if (user == null) {
            return null;
        }

        User current = userRepository.findById(user.getUserId());

        return current == null || !current.isActive() ? null : current;
    }

    public User authenticate(String username, char[] password) {

        if (username == null || username.isBlank()
                || password == null || password.length == 0) {
            return null;
        }

        char[] passwordCopy = password.clone();

        try {
            User user = userRepository.findByUsername(username);

            if (user == null || !user.isActive()) {
                return null;
            }

            return passwordService.verify(
                    passwordCopy,
                    user.getPasswordHash()
            ) ? user : null;

        } finally {
            Arrays.fill(passwordCopy, '\0');
        }
    }
}
