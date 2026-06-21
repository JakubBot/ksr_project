package pl.ksr.gateway.messaging;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import pl.ksr.gateway.api.TimeoutService;
import pl.ksr.gateway.config.RabbitConfig;

@Component
public class ReplyListener {

    private final SimpMessagingTemplate ws;
    private final TimeoutService timeouts;

    ReplyListener(SimpMessagingTemplate ws, TimeoutService timeouts) {
        this.ws = ws;
        this.timeouts = timeouts;
    }

    @RabbitListener(queues = RabbitConfig.REPLIES_Q)
    public void onReply(ReplyMessage reply) {
        timeouts.cancel(reply.correlationId());
        ws.convertAndSend("/topic/replies", reply);
    }
}
