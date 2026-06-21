package pl.ksr.foodorder.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import pl.ksr.foodorder.config.RabbitConfig;
import pl.ksr.foodorder.service.MenuService;
import pl.ksr.foodorder.service.OrderService;

@Component
public class QueryProcessor {

    private static final Logger log = LoggerFactory.getLogger(QueryProcessor.class);

    private final RabbitTemplate rabbit;
    private final OrderService orderService;
    private final MenuService menuService;

    QueryProcessor(RabbitTemplate rabbit, OrderService orderService, MenuService menuService) {
        this.rabbit = rabbit;
        this.orderService = orderService;
        this.menuService = menuService;
    }

    @RabbitListener(queues = RabbitConfig.QUERIES_Q, containerFactory = "queryContainerFactory")
    public void handle(QueryMessage msg) {
        log.info("[{}] thread={} type={}", msg.correlationId(), Thread.currentThread().getName(), msg.type());
        ReplyMessage reply;
        try {
            reply = dispatch(msg);
        } catch (Exception e) {
            log.error("[{}] failed: {}", msg.correlationId(), e.getMessage());
            reply = new ReplyMessage(msg.correlationId(), false, null, e.getMessage());
        }
        rabbit.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.REPLIES_KEY, reply);
    }

    private ReplyMessage dispatch(QueryMessage msg) {
        return switch (msg.type()) {
            case "GET_MENU" -> new ReplyMessage(msg.correlationId(), true,
                    menuService.getMenu(), null);
            case "GET_ORDERS" -> new ReplyMessage(msg.correlationId(), true,
                    orderService.findAll(), null);
            case "GET_ORDER" -> new ReplyMessage(msg.correlationId(), true,
                    orderService.findById(toLong(msg.params().get("orderId"))), null);
            default -> new ReplyMessage(msg.correlationId(), false, null, "unknown query: " + msg.type());
        };
    }

    private Long toLong(Object v) {
        return ((Number) v).longValue();
    }
}
