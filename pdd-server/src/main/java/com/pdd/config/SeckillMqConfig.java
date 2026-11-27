package com.pdd.config;


import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;



@Configuration
@Slf4j
public class SeckillMqConfig {

    /**
     * 发送端可靠性配置：开启 mandatory + 注册路由失败回调。
     * 消息路由不到任何队列时（交换机/绑定配置错误）会触发回调，避免静默丢消息。
     */
    @Autowired
    public void configureRabbitTemplate(RabbitTemplate rabbitTemplate) {
        rabbitTemplate.setMandatory(true);
        rabbitTemplate.setReturnsCallback(returned -> log.warn(
                "消息路由失败(无队列接收): exchange={}, routingKey={}, messageId={}, replyText={}",
                returned.getExchange(), returned.getRoutingKey(),
                returned.getMessage().getMessageProperties().getCorrelationId(),
                returned.getReplyText()));
    }

    //秒杀交换机
    public static final String SECKILL_EXCHANGE = "seckill.direct";

    //秒杀队列
    public static final String SECKILL_QUEUE = "seckill.order.queue";

    //秒杀路由键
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
