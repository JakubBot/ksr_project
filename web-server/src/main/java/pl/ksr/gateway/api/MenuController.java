package pl.ksr.gateway.api;

import org.springframework.amqp.core.MessagePostProcessor;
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

    private static final String TTL_MS = String.valueOf(TimeoutService.TIMEOUT_SECONDS * 1000);

    private final RabbitTemplate rabbit;
    private final TimeoutService timeouts;

    MenuController(RabbitTemplate rabbit, TimeoutService timeouts) {
        this.rabbit = rabbit;
        this.timeouts = timeouts;
    }

    @GetMapping
    public ResponseEntity<Map<String, String>> getMenu() {
        String cid = UUID.randomUUID().toString();
        rabbit.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.QUERIES_KEY,
                new QueryMessage(cid, "GET_MENU", Map.of()), withTtl());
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
