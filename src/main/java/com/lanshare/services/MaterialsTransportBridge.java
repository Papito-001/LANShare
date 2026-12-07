package com.lanshare.services;

import com.lanshare.network.MessageType;
import java.util.*;

public class MaterialsTransportBridge implements ClientMaterialService.Transport {

    @FunctionalInterface
    public interface Sender {
        Object send(MessageType type, Map<String, Object> payload) throws Exception;
    }

    private final Sender sender;

    public MaterialsTransportBridge(Sender sender) {
        this.sender = sender;
    }

    @Override
    public Object send(String messageType, Map<String, Object> payload) throws Exception {
        MessageType type;
        try {
            type = MessageType.valueOf(messageType);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("Unknown message type: " + messageType);
        }
        return sender.send(type, payload);
    }

    public static ClientMaterialService serviceFor(Sender sender, String classroomId) {
        return new ClientMaterialService(new MaterialsTransportBridge(sender), classroomId);
    }

}