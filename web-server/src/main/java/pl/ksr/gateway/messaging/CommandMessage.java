package pl.ksr.gateway.messaging;

import java.util.Map;

public record CommandMessage(String correlationId, String type, Map<String, Object> payload) {}
