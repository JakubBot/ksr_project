package pl.ksr.gateway.api;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import pl.ksr.gateway.messaging.ReplyMessage;

import java.util.concurrent.*;

@Service
public class TimeoutService {

    static final int TIMEOUT_SECONDS = 5;

    private final ConcurrentHashMap<String, ScheduledFuture<?>> pending = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(4);
    private final SimpMessagingTemplate ws;

    TimeoutService(SimpMessagingTemplate ws) {
        this.ws = ws;
    }

    public void register(String correlationId) {
        ScheduledFuture<?> future = scheduler.schedule(() -> expire(correlationId), TIMEOUT_SECONDS, TimeUnit.SECONDS);
        pending.put(correlationId, future);
    }

    public void cancel(String correlationId) {
        ScheduledFuture<?> f = pending.remove(correlationId);
        if (f != null) f.cancel(false);
    }

    private void expire(String correlationId) {
        pending.remove(correlationId);
        ws.convertAndSend("/topic/replies",
                new ReplyMessage(correlationId, false, null, "timeout"));
    }
}
