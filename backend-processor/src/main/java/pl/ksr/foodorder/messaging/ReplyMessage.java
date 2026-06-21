package pl.ksr.foodorder.messaging;

public record ReplyMessage(String correlationId, boolean success, Object data, String error) {}
