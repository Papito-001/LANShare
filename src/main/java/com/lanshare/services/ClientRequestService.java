
package com.lanshare.services;

import com.lanshare.network.ClientSessionManager;
import com.lanshare.network.MessageType;
import com.lanshare.network.NetworkMessage;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

public class ClientRequestService {

    private final ClientSessionManager sessionManager;

    public ClientRequestService(ClientSessionManager sessionManager) {
        this.sessionManager = sessionManager;
    }

    public NetworkMessage send(
            MessageType type,
            Map<String, Object> payload) throws IOException {

        if (!sessionManager.isConnected()) {
            throw new IOException("Not connected to the classroom server.");
        }

        NetworkMessage request = new NetworkMessage(
                UUID.randomUUID().toString(),
                type,
                payload,
                false,
                null
        );

        return sessionManager.sendRequest(request);
    }

    public NetworkMessage ping() throws IOException {
        return send(MessageType.PING, Map.of());
    }

    public NetworkMessage login(
            String username,
            char[] password) throws IOException {

        try {
            NetworkMessage request = new NetworkMessage(
                    UUID.randomUUID().toString(),
                    MessageType.LOGIN,
                    Map.of(
                            "username", username,
                            "password", new String(password)
                    ),
                    false,
                    null
            );

            return sessionManager.sendRequest(request);

        } finally {
            java.util.Arrays.fill(password, '\0');
        }
    }

    public NetworkMessage logout() throws IOException {
        return send(MessageType.LOGOUT, Map.of());
    }
}
