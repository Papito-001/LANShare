package com.lanshare.services;

import com.lanshare.network.*;
import com.lanshare.ui.*;
import java.util.*;
import java.io.*;

public class MaterialsSender implements MaterialsTransportBridge.Sender {

    private final ClientRequestService requestService;

    public MaterialsSender(ClientRequestService requestService) {
        this.requestService = requestService;
    }

    @Override
    public Object send(MessageType type, Map<String, Object> payload) throws Exception {
        NetworkMessage response = requestService.send(type, payload);

        if (response == null) {
            throw new IOException("No response from server.");
        }
        if (!response.isSuccessful()) {
            throw new IOException(response.getMessage());
        }

        if (type == MessageType.GET_CLASSROOM_MATERIALS) {
            return response.get("materials");
        }
        return response.getPayload();
    }

    public MaterialsPanel instructorPanel(String classroomId) {
        return MaterialsPanelFactory.instructorPanel(this, classroomId);
    }

    public MaterialsPanel studentPanel(String classroomId) {
        return MaterialsPanelFactory.studentPanel(this, classroomId);
    }
}