package com.pdd.config;


import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;



@Configuration
public class SeckillMqConfig {

    /**
     * RabbitMQ 使用 JSON 序列化（默认 Java 序列化，消息不可读且依赖类版本）
     * Spring Boot 会自动把它应用到 RabbitTemplate 与 Listener 容器
     */
    @Bean
    public MessageConverter jacksonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }

    //秒杀交换机
    public static final String SECKILL_EXCHANGE = "seckill.direct";

    //秒杀队列
    public static final String SECKILL_QUEUE = "seckill.order.queue";

    public static final String SECKILL_ROUTING_KEY = "seckill.order";

    @Bean
    public Queue seckillQueue() {//秒杀队列
        //开启持久化队列
        return QueueBuilder.durable(SECKILL_QUEUE).build();
    }

    @Bean
    public DirectExchange seckillExchange() {//秒杀交换机
        return new DirectExchange(SECKILL_EXCHANGE);
    }

    @Bean
    public Binding seckillBinding(Queue seckillQueue, DirectExchange seckillExchange) {
        return BindingBuilder.bind(seckillQueue).to(seckillExchange).with(SECKILL_ROUTING_KEY);
    }
}
