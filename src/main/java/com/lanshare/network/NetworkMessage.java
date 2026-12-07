
package com.lanshare.network;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class NetworkMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String requestId;
    private final MessageType type;
    private final Map<String, Object> payload;
    private final boolean successful;
    private final String message;

    public NetworkMessage(MessageType type, Map<String, Object> payload) {
        this(
                UUID.randomUUID().toString(),
                type,
                payload,
                true,
                ""
        );
    }

    public NetworkMessage(
            String requestId,
            MessageType type,
            Map<String, Object> payload,
            boolean successful,
            String message) {

        this.requestId = requestId;
        this.type = type;
        this.payload = payload == null ? new HashMap<>() : payload;
        this.successful = successful;
        this.message = message == null ? "" : message;
    }

    public static NetworkMessage success(
            String requestId,
            MessageType type,
            Map<String, Object> payload,
            String message) {

        return new NetworkMessage(
                requestId, type, payload, true, message
        );
    }

    public static NetworkMessage error(
            String requestId,
            String message) {

        return new NetworkMessage(
                requestId,
                MessageType.ERROR,
                new HashMap<>(),
                false,
                message
        );
    }

    public String getRequestId() {
        return requestId;
    }

    public MessageType getType() {
        return type;
    }

    public Map<String, Object> getPayload() {
        return payload;
    }

    public boolean isSuccessful() {
        return successful;
    }

    public String getMessage() {
        return message;
    }

    public Object get(String key) {
        return payload.get(key);
    }

    public void put(String key, Object value) {
        payload.put(key, value);
    }
}
