package com.lanshare.network;
import com.lanshare.models.User;

import java.util.*;

public class MaterialDispatchAdapter {

    private final MaterialMessageRoutes routes;

    public MaterialDispatchAdapter() {
        this.routes = new MaterialMessageRoutes();
    }

    public MaterialDispatchAdapter(MaterialMessageRoutes routes) {
        this.routes = routes;
    }

    public boolean canHandle(NetworkMessage request) {
        return request != null && routes.isMaterialType(request.getType());
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> handle(User user, NetworkMessage request) throws Exception {
        Object value = routes.route(user, request.getType(), request.getPayload())
                .orElseThrow(() -> new IllegalArgumentException("Not a material request."));

        Map<String, Object> responsePayload = new HashMap<>();

        if (request.getType() == MessageType.GET_CLASSROOM_MATERIALS) {
            responsePayload.put("materials", value);
        } else if (value instanceof Map) {
            responsePayload.putAll((Map<String, Object>) value);
        } else {
            responsePayload.put("result", value);
        }

        return responsePayload;
    }
}