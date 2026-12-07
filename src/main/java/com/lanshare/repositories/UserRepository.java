
package com.lanshare.repositories;

import com.lanshare.database.MongoDBConnection;
import com.lanshare.models.User;
import com.lanshare.models.UserRole;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.ReplaceOptions;
import org.bson.Document;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class UserRepository {

    private final MongoCollection<Document> users;

    public UserRepository() {
        this.users = MongoDBConnection.getDatabase()
                .getCollection("users");
    }

    public void create(User user) {
        String username = normalizeUsername(user.getUsername());

        if (usernameExists(username)) {
            throw new IllegalArgumentException(
                    "Username is already taken."
            );
        }

        Document document = new Document("_id", user.getUserId())
                .append("fullName", user.getFullName())
                .append("username", username)
                .append("displayUsername", user.getUsername().trim())
                .append("passwordHash", user.getPasswordHash())
                .append("role", user.getRole().name())
                .append("active", user.isActive());

        users.insertOne(document);
    }

    public User findById(String userId) {
        Document document = users.find(
                Filters.eq("_id", userId)
        ).first();

        return document == null ? null : toUser(document);
    }

    public User findByUsername(String username) {
        Document document = users.find(
                Filters.eq("username", normalizeUsername(username))
        ).first();

        return document == null ? null : toUser(document);
    }

    public List<User> findAll() {
        List<User> result = new ArrayList<>();

        for (Document document : users.find()) {
            result.add(toUser(document));
        }

        return result;
    }

    public List<User> findByRole(UserRole role) {
        List<User> result = new ArrayList<>();

        for (Document document : users.find(
                Filters.eq("role", role.name())
        )) {
            result.add(toUser(document));
        }

        return result;
    }

    public void update(User user) {
        Document updated = new Document("_id", user.getUserId())
                .append("fullName", user.getFullName())
                .append("username", normalizeUsername(user.getUsername()))
                .append("displayUsername", user.getUsername().trim())
                .append("passwordHash", user.getPasswordHash())
                .append("role", user.getRole().name())
                .append("active", user.isActive());

        users.replaceOne(
                Filters.eq("_id", user.getUserId()),
                updated
        );
    }

    public void updateActiveStatus(String userId, boolean active) {
        users.updateOne(
                Filters.eq("_id", userId),
                new Document("$set", new Document("active", active))
        );
    }

    public boolean usernameExists(String username) {
        return users.find(
                Filters.eq("username", normalizeUsername(username))
        ).first() != null;
    }

    public long count() {
        return users.countDocuments();
    }

    private User toUser(Document document) {

        String display = document.getString("displayUsername");

        return new User(
                document.getString("_id"),
                document.getString("fullName"),
                display != null ? display : document.getString("username"),
                document.getString("passwordHash"),
                UserRole.valueOf(document.getString("role")),
                document.getBoolean("active", true)
        );

    }

    private String normalizeUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "Username cannot be empty."
            );
        }

        return username.trim().toLowerCase(Locale.ROOT);
    }
}
