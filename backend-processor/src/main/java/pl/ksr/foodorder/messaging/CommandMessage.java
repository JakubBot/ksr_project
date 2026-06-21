package pl.ksr.foodorder.messaging;

import java.util.Map;

public record CommandMessage(String correlationId, String type, Map<String, Object> payload) {}
