package pl.ksr.gateway.messaging;

public record ReplyMessage(String correlationId, boolean success, Object data, String error) {}
