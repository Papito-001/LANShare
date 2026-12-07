
package com.lanshare.network;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Map;

public class NetworkMessageCodec {

    private static final int MAX_MESSAGE_SIZE = 32 * 1024 * 1024; // 32 MB

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    public void writeMessage(
            DataOutputStream output,
            NetworkMessage message) throws IOException {

        byte[] data = objectMapper.writeValueAsBytes(message);

        if (data.length > MAX_MESSAGE_SIZE) {
            throw new IOException("Message exceeds maximum allowed size.");
        }

        output.writeInt(data.length);
        output.write(data);
        output.flush();
    }

    public NetworkMessage readMessage(
            DataInputStream input) throws IOException {

        int messageLength = input.readInt();

        if (messageLength <= 0 || messageLength > MAX_MESSAGE_SIZE) {
            throw new IOException("Invalid message size.");
        }

        byte[] data = new byte[messageLength];
        input.readFully(data);

        try {
            Map<String, Object> messageData =
                    objectMapper.readValue(data, Map.class);

            String requestId = (String) messageData.get("requestId");
            String typeValue = (String) messageData.get("type");
            String message = (String) messageData.get("message");

            boolean successful = Boolean.TRUE.equals(
                    messageData.get("successful")
            );

            @SuppressWarnings("unchecked")
            Map<String, Object> payload =
                    (Map<String, Object>) messageData.get("payload");

            MessageType type = MessageType.valueOf(typeValue);

            return new NetworkMessage(
                    requestId,
                    type,
                    payload,
                    successful,
                    message
            );

        } catch (RuntimeException exception) {
            throw new IOException("Invalid network message.", exception);
        }
    }
}
