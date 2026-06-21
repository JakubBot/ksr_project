package pl.ksr.gateway.api;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pl.ksr.gateway.config.RabbitConfig;
import pl.ksr.gateway.messaging.CommandMessage;
import pl.ksr.gateway.messaging.QueryMessage;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final RabbitTemplate rabbit;

    OrderController(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> create(@RequestBody Map<String, Object> payload) {
        String correlationId = UUID.randomUUID().toString();
        rabbit.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.COMMANDS_KEY,
                new CommandMessage(correlationId, "CREATE_ORDER", payload));
        return ResponseEntity.accepted().body(Map.of("correlationId", correlationId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> cancel(@PathVariable String id) {
        String correlationId = UUID.randomUUID().toString();
        rabbit.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.COMMANDS_KEY,
                new CommandMessage(correlationId, "CANCEL_ORDER", Map.of("orderId", id)));
        return ResponseEntity.accepted().body(Map.of("correlationId", correlationId));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<Map<String, String>> updateStatus(
            @PathVariable String id,
            @RequestBody Map<String, Object> body) {
        String correlationId = UUID.randomUUID().toString();
        body.put("orderId", id);
        rabbit.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.COMMANDS_KEY,
                new CommandMessage(correlationId, "UPDATE_STATUS", body));
        return ResponseEntity.accepted().body(Map.of("correlationId", correlationId));
    }

    @GetMapping
    public ResponseEntity<Map<String, String>> getOrders() {
        String correlationId = UUID.randomUUID().toString();
        rabbit.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.QUERIES_KEY,
                new QueryMessage(correlationId, "GET_ORDERS", Map.of()));
        return ResponseEntity.accepted().body(Map.of("correlationId", correlationId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, String>> getOrder(@PathVariable String id) {
        String correlationId = UUID.randomUUID().toString();
        rabbit.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.QUERIES_KEY,
                new QueryMessage(correlationId, "GET_ORDER", Map.of("orderId", id)));
        return ResponseEntity.accepted().body(Map.of("correlationId", correlationId));
    }
}
