package pl.ksr.gateway.api;

import org.springframework.amqp.core.MessagePostProcessor;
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

    private static final String TTL_MS = String.valueOf(TimeoutService.TIMEOUT_SECONDS * 1000);

    private final RabbitTemplate rabbit;
    private final TimeoutService timeouts;

    OrderController(RabbitTemplate rabbit, TimeoutService timeouts) {
        this.rabbit = rabbit;
        this.timeouts = timeouts;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> create(@RequestBody Map<String, Object> payload) {
        String cid = UUID.randomUUID().toString();
        rabbit.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.COMMANDS_KEY,
                new CommandMessage(cid, "CREATE_ORDER", payload), withTtl());
        timeouts.register(cid);
        return ResponseEntity.accepted().body(Map.of("correlationId", cid));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> cancel(@PathVariable String id) {
        String cid = UUID.randomUUID().toString();
        rabbit.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.COMMANDS_KEY,
                new CommandMessage(cid, "CANCEL_ORDER", Map.of("orderId", id)), withTtl());
        timeouts.register(cid);
        return ResponseEntity.accepted().body(Map.of("correlationId", cid));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<Map<String, String>> updateStatus(
            @PathVariable String id, @RequestBody Map<String, Object> body) {
        String cid = UUID.randomUUID().toString();
        body.put("orderId", id);
        rabbit.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.COMMANDS_KEY,
                new CommandMessage(cid, "UPDATE_STATUS", body), withTtl());
        timeouts.register(cid);
        return ResponseEntity.accepted().body(Map.of("correlationId", cid));
    }

    @GetMapping
    public ResponseEntity<Map<String, String>> getOrders() {
        String cid = UUID.randomUUID().toString();
        rabbit.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.QUERIES_KEY,
                new QueryMessage(cid, "GET_ORDERS", Map.of()), withTtl());
        timeouts.register(cid);
        return ResponseEntity.accepted().body(Map.of("correlationId", cid));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, String>> getOrder(@PathVariable String id) {
        String cid = UUID.randomUUID().toString();
        rabbit.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.QUERIES_KEY,
                new QueryMessage(cid, "GET_ORDER", Map.of("orderId", id)), withTtl());
        timeouts.register(cid);
        return ResponseEntity.accepted().body(Map.of("correlationId", cid));
    }

    private MessagePostProcessor withTtl() {
        return msg -> {
            msg.getMessageProperties().setExpiration(TTL_MS);
            return msg;
        };
    }
}
