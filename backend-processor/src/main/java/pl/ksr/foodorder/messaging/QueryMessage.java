package pl.ksr.foodorder.messaging;

import java.util.Map;

public record QueryMessage(String correlationId, String type, Map<String, Object> params) {}
