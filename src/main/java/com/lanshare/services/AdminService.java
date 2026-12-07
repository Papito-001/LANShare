
package com.lanshare.services;

import com.lanshare.models.User;
import com.lanshare.models.UserRole;
import com.lanshare.repositories.UserRepository;

import java.util.List;
import java.util.UUID;

public class AdminService {

    private final UserRepository userRepository;

    private final PasswordService passwordService;

    public AdminService() {
        this.userRepository = new UserRepository();
        this.passwordService = new PasswordService();
    }

    // Create a new user account
    public User createUser(
            UserRole creatorRole,
            String fullName,
            String username,
            char[] password,
            UserRole newUserRole
    ) {

        requireAdmin(creatorRole);

        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Full name is required.");
        }

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username is required.");
        }

        if (password == null || password.length < 8) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters."
            );
        }

        if (newUserRole == null) {
            throw new IllegalArgumentException("User role is required.");
        }

        String passwordHash =
                passwordService.hash(password);

        User user = new User(
                UUID.randomUUID().toString(),
                fullName.trim(),
                username.trim(),
                passwordHash,
                newUserRole
        );

        userRepository.create(user);

        return user;
    }

    // Retrieve all users
    public List<User> getAllUsers(UserRole requesterRole) {
        requireAdmin(requesterRole);
        return userRepository.findAll();
    }

    // Retrieve users by role
    public List<User> getUsersByRole(
            UserRole requesterRole,
            UserRole targetRole
    ) {
        requireAdmin(requesterRole);

        if (targetRole == null) {
            throw new IllegalArgumentException("Target role is required.");
        }

        return userRepository.findByRole(targetRole);
    }

    // Find a user by ID
    public User getUserById(
            UserRole requesterRole,
            String userId
    ) {
        requireAdmin(requesterRole);

        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("User ID is required.");
        }

        return userRepository.findById(userId);
    }

    // Update user information
    public void updateUser(
            UserRole requesterRole,
            String userId,
            String fullName,
            String username
    ) {
        requireAdmin(requesterRole);

        User user = userRepository.findById(userId);

        if (user == null) {
            throw new IllegalArgumentException("User does not exist.");
        }

        user.setFullName(fullName);
        user.setUsername(username);

        userRepository.update(user);
    }

    // Reset a user's password
    public void resetPassword(
            UserRole requesterRole,
            String userId,
            char[] newPassword
    ) {
        requireAdmin(requesterRole);

        if (newPassword == null || newPassword.length < 8) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters."
            );
        }

        User user = userRepository.findById(userId);

        if (user == null) {
            throw new IllegalArgumentException("User does not exist.");
        }

        user.setPasswordHash(
                passwordService.hash(newPassword)
        );

        userRepository.update(user);
    }

    // Activate or deactivate an account
    public void setUserActiveStatus(
            UserRole requesterRole,
            String userId,
            boolean active
    ) {
        requireAdmin(requesterRole);

        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("User ID is required.");
        }

        User user = userRepository.findById(userId);

        if (user == null) {
            throw new IllegalArgumentException("User does not exist.");
        }

        userRepository.updateActiveStatus(userId, active);
    }

    // Count all registered users
    public long getUserCount(UserRole requesterRole) {
        requireAdmin(requesterRole);
        return userRepository.count();
    }

    private void requireAdmin(UserRole role) {
        if (role != UserRole.ADMIN) {
            throw new SecurityException(
                    "Administrator privileges are required."
            );
        }
    }
}
