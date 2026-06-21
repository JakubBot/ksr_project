package pl.ksr.foodorder.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE      = "food.exchange";
    public static final String COMMANDS_KEY  = "commands";
    public static final String QUERIES_KEY   = "queries";
    public static final String REPLIES_KEY   = "replies";
    public static final String COMMANDS_Q    = "food.commands";
    public static final String QUERIES_Q     = "food.queries";
    public static final String REPLIES_Q     = "food.replies";
    public static final String COMMANDS_DLQ  = "food.commands.dlq";

    @Bean
    public DirectExchange foodExchange() {
        return new DirectExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue commandsQueue() {
        return QueueBuilder.durable(COMMANDS_Q)
                .withArgument("x-dead-letter-exchange", "")
                .withArgument("x-dead-letter-routing-key", COMMANDS_DLQ)
                .build();
    }

    @Bean
    public Queue queriesQueue() {
        return QueueBuilder.durable(QUERIES_Q).build();
    }

    @Bean
    public Queue repliesQueue() {
        return QueueBuilder.durable(REPLIES_Q).build();
    }

    @Bean
    public Queue commandsDlq() {
        return QueueBuilder.durable(COMMANDS_DLQ).build();
    }

    @Bean
    public Binding commandsBinding() {
        return BindingBuilder.bind(commandsQueue()).to(foodExchange()).with(COMMANDS_KEY);
    }

    @Bean
    public Binding queriesBinding() {
        return BindingBuilder.bind(queriesQueue()).to(foodExchange()).with(QUERIES_KEY);
    }

    @Bean
    public Binding repliesBinding() {
        return BindingBuilder.bind(repliesQueue()).to(foodExchange()).with(REPLIES_KEY);
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory cf, Jackson2JsonMessageConverter converter) {
        RabbitTemplate template = new RabbitTemplate(cf);
        template.setMessageConverter(converter);
        return template;
    }

    @Bean
    public ThreadPoolTaskExecutor commandExecutor() {
        ThreadPoolTaskExecutor ex = new ThreadPoolTaskExecutor();
        ex.setCorePoolSize(4);
        ex.setMaxPoolSize(4);
        ex.setQueueCapacity(50);
        ex.setThreadNamePrefix("cmd-worker-");
        ex.initialize();
        return ex;
    }

    @Bean
    public ThreadPoolTaskExecutor queryExecutor() {
        ThreadPoolTaskExecutor ex = new ThreadPoolTaskExecutor();
        ex.setCorePoolSize(4);
        ex.setMaxPoolSize(4);
        ex.setQueueCapacity(50);
        ex.setThreadNamePrefix("qry-worker-");
        ex.initialize();
        return ex;
    }

    @Bean
    public SimpleRabbitListenerContainerFactory commandContainerFactory(
            ConnectionFactory cf,
            Jackson2JsonMessageConverter converter,
            ThreadPoolTaskExecutor commandExecutor) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(cf);
        factory.setMessageConverter(converter);
        factory.setTaskExecutor(commandExecutor);
        factory.setConcurrentConsumers(4);
        factory.setMaxConcurrentConsumers(4);
        factory.setChannelTransacted(true);
        factory.setDefaultRequeueRejected(false);
        return factory;
    }

    @Bean
    public SimpleRabbitListenerContainerFactory queryContainerFactory(
            ConnectionFactory cf,
            Jackson2JsonMessageConverter converter,
            ThreadPoolTaskExecutor queryExecutor) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(cf);
        factory.setMessageConverter(converter);
        factory.setTaskExecutor(queryExecutor);
        factory.setConcurrentConsumers(4);
        factory.setMaxConcurrentConsumers(4);
        factory.setDefaultRequeueRejected(false);
        return factory;
    }
}
