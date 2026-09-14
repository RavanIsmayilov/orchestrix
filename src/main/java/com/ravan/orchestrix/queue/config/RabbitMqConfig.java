package com.ravan.orchestrix.queue.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMqConfig {

    public static final String EVENTS_EXCHANGE = "orchestrix.events";
    public static final String EVENTS_QUEUE = "orchestrix.events.q";
    public static final String EVENTS_ROUTING_KEY = "orchestrix.events";

    public static final String EVENTS_DLX = "orchestrix.events.dlx";
    public static final String EVENTS_DLQ = "orchestrix.events.dlq";

    public static final String TASKS_EXCHANGE = "orchestrix.tasks";
    public static final String TASKS_DLX = "orchestrix.tasks.dlx";
    public static final String TASKS_DLQ = "orchestrix.tasks.dlq";

    @Bean
    public DirectExchange eventsExchange() {
        return new DirectExchange(EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public DirectExchange eventsDeadLetterExchange() {
        return new DirectExchange(EVENTS_DLX, true, false);
    }

    @Bean
    public Queue eventsDeadLetterQueue() {
        return QueueBuilder.durable(EVENTS_DLQ).build();
    }

    @Bean
    public Binding eventsDeadLetterBinding() {
        return BindingBuilder.bind(eventsDeadLetterQueue()).to(eventsDeadLetterExchange()).with(EVENTS_ROUTING_KEY);
    }

    @Bean
    public Queue eventsQueue() {
        return QueueBuilder.durable(EVENTS_QUEUE)
                .withArgument("x-dead-letter-exchange", EVENTS_DLX)
                .withArgument("x-dead-letter-routing-key", EVENTS_ROUTING_KEY)
                .build();
    }

    @Bean
    public Binding eventsBinding() {
        return BindingBuilder.bind(eventsQueue()).to(eventsExchange()).with(EVENTS_ROUTING_KEY);
    }

    @Bean
    public DirectExchange tasksDeadLetterExchange() {
        return new DirectExchange(TASKS_DLX, true, false);
    }

    @Bean
    public Queue tasksDeadLetterQueue() {
        return QueueBuilder.durable(TASKS_DLQ).build();
    }

    @Bean
    public Binding tasksDeadLetterBinding() {
        return BindingBuilder.bind(tasksDeadLetterQueue()).to(tasksDeadLetterExchange()).with(TASKS_DLQ);
    }

    @Bean
    public DirectExchange tasksExchange() {
        return new DirectExchange(TASKS_EXCHANGE, true, false);
    }

    @Bean
    public Jackson2JsonMessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, Jackson2JsonMessageConverter converter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(converter);
        template.setMandatory(true);
        return template;
    }
}
