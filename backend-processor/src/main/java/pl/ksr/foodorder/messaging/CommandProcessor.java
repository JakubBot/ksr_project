package pl.ksr.foodorder.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import pl.ksr.foodorder.config.RabbitConfig;
import pl.ksr.foodorder.service.OrderService;

@Component
public class CommandProcessor {

    private static final Logger log = LoggerFactory.getLogger(CommandProcessor.class);

    private final RabbitTemplate rabbit;
    private final OrderService orderService;

    CommandProcessor(RabbitTemplate rabbit, OrderService orderService) {
        this.rabbit = rabbit;
        this.orderService = orderService;
    }

    @RabbitListener(queues = RabbitConfig.COMMANDS_Q, containerFactory = "commandContainerFactory")
    public void handle(CommandMessage msg) {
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

    private ReplyMessage dispatch(CommandMessage msg) {
        return switch (msg.type()) {
            case "CREATE_ORDER" -> new ReplyMessage(msg.correlationId(), true,
                    orderService.create(msg.payload()), null);
            case "CANCEL_ORDER" -> new ReplyMessage(msg.correlationId(), true,
                    orderService.cancel(toLong(msg.payload().get("orderId"))), null);
            case "UPDATE_STATUS" -> new ReplyMessage(msg.correlationId(), true,
                    orderService.updateStatus(
                            toLong(msg.payload().get("orderId")),
                            (String) msg.payload().get("status")), null);
            default -> new ReplyMessage(msg.correlationId(), false, null, "unknown command: " + msg.type());
        };
    }

    private Long toLong(Object v) {
        return ((Number) v).longValue();
    }
}
