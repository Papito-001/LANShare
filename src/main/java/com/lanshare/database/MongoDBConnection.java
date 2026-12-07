
package com.lanshare.database;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;

public final class MongoDBConnection {

    private static final String DATABASE_NAME = "lanshare_classroom";

    private static final String CONNECTION_STRING =
            System.getenv().getOrDefault(
                    "LANSHARE_MONGODB_URI",
                    "mongodb://localhost:27017"
            );

    private static final MongoClient CLIENT =
            MongoClients.create(CONNECTION_STRING);

    private static final MongoDatabase DATABASE =
            CLIENT.getDatabase(DATABASE_NAME);

    private MongoDBConnection() {
    }

    public static MongoDatabase getDatabase() {
        return DATABASE;
    }

    public static void close() {
        CLIENT.close();
    }
}
