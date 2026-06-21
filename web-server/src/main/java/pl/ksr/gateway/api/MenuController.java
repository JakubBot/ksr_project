package pl.ksr.gateway.api;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pl.ksr.gateway.config.RabbitConfig;
import pl.ksr.gateway.messaging.QueryMessage;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/menu")
public class MenuController {

    private final RabbitTemplate rabbit;

    MenuController(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    @GetMapping
    public ResponseEntity<Map<String, String>> getMenu() {
        String correlationId = UUID.randomUUID().toString();
        rabbit.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.QUERIES_KEY,
                new QueryMessage(correlationId, "GET_MENU", Map.of()));
        return ResponseEntity.accepted().body(Map.of("correlationId", correlationId));
    }
}
