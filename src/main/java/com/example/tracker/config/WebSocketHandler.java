package com.example.tracker.config;

import com.example.tracker.dto.AlertDto;
import com.example.tracker.model.Mention;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

@Component
public class WebSocketHandler extends TextWebSocketHandler {

    private final Set<WebSocketSession> sessions = new CopyOnWriteArraySet<>();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sessions.add(session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        sessions.remove(session);
    }

    // Broadcast a mention to all connected clients
    public void broadcastMention(Mention mention) {
        broadcast("mention", mention);
    }

    // Broadcast an alert to all connected clients
    public void broadcastAlert(AlertDto alert) {
        broadcast("alert", alert);
    }

    // Internal method to send message
    private void broadcast(String type, Object data) {
        String payload;
        try {
            payload = objectMapper.writeValueAsString(new WsMessage(type, data));
        } catch (Exception e) {
            return;
        }

        for (WebSocketSession session : sessions) {
            if (session.isOpen()) {
                try {
                    session.sendMessage(new TextMessage(payload));
                } catch (Exception ignored) {}
            }
        }
    }

    // Wrapper class to distinguish message type
    private static class WsMessage {
        public String type;
        public Object data;

        public WsMessage(String type, Object data) {
            this.type = type;
            this.data = data;
        }
    }
}
