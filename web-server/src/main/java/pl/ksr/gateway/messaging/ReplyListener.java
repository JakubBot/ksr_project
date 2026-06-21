package pl.ksr.gateway.messaging;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import pl.ksr.gateway.config.RabbitConfig;

@Component
public class ReplyListener {

    private final SimpMessagingTemplate ws;

    ReplyListener(SimpMessagingTemplate ws) {
        this.ws = ws;
    }

    @RabbitListener(queues = RabbitConfig.REPLIES_Q)
    public void onReply(ReplyMessage reply) {
        ws.convertAndSend("/topic/replies/" + reply.correlationId(), reply);
    }
}
