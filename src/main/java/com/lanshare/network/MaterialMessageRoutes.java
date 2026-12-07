package com.lanshare.network;

import com.lanshare.models.User;

import java.util.*;

public class MaterialMessageRoutes {

    private final MaterialRequestHandler handler;

    public MaterialMessageRoutes(MaterialRequestHandler handler) {
        this.handler = handler;
    }

    public MaterialMessageRoutes() {
        this(new MaterialRequestHandler());
    }

    public boolean isMaterialType(MessageType type) {
        return type != null && handler.handles(type.name());
    }

    public Optional<Object> route(User user, MessageType type, Map<String, Object> payload) throws Exception {
        if (!isMaterialType(type)) {
            return Optional.empty();
        }
        Object result = handler.handle(user, type.name(), payload);
        return Optional.ofNullable(result == null ? Map.of() : result);
    }

}