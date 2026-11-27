package com.pdd.config;

import cn.hutool.core.lang.UUID;
import org.springframework.amqp.core.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 聊天消息 MQ 配置（fanout 广播，支持多实例）。
 *
 * 拓扑：
 *   producer ──> chat.fanout（FanoutExchange）
 *                    ├─> chat.push.{instanceId}（每台实例各自一个队列）──> 本实例消费者
 *                    └─> ...
 *
 * fanout 会把一条消息复制给所有绑定的队列，所以每台实例都能收到一份；
 * 每台实例再「幂等落库 + 查本地 sessionManager 推送」，谁本地有接收方谁就推。
 */
@Configuration
public class ChatMqConfig {

    //==================== 广播交换机 ====================
    public static final String MESSAGE_EXCHANGE = "chat.fanout";

    //==================== 死信交换机/队列/路由键 ====================
    public static final String DEAD_LETTER_EXCHANGE = "message.dlx";
    public static final String DEAD_LETTER_QUEUE = "message.dlq";
    public static final String DEAD_LETTER_ROUTING_KEY = "message.dead";

    /** 本实例唯一标识（每个进程启动生成一个），用于给本实例的专属队列命名 */
    private final String instanceId = UUID.randomUUID().toString(true);

    /**
     * 广播交换机：一条消息复制给所有绑定的队列（每台实例各一个）。
     */
    @Bean
    public FanoutExchange messageExchange() {
        return new FanoutExchange(MESSAGE_EXCHANGE);
    }

    /**
     * 本实例专属队列：名字带 instanceId，多实例时各自独立。
     * autoDelete：实例下线后自动删除，不残留。
     * 绑定死信交换机：落库系统异常时 nack 的消息进 DLQ。
     */
    @Bean
    public Queue instanceQueue() {
        return QueueBuilder.nonDurable("chat.push." + instanceId)// 本实例专属队列
                .autoDelete()
                .deadLetterExchange(DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(DEAD_LETTER_ROUTING_KEY)
                .build();
    }
    /**
     * 绑定广播交换机和本实例专属队列。
     */
    @Bean
    public Binding instanceBinding(@Qualifier("instanceQueue") Queue instanceQueue,
                                   @Qualifier("messageExchange") FanoutExchange messageExchange) {
        return BindingBuilder.bind(instanceQueue).to(messageExchange);
    }

    //==================== 死信队列 ====================
    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(DEAD_LETTER_QUEUE).build();
    }

    //==================== 死信交换机 ====================
    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(DEAD_LETTER_EXCHANGE);
    }

    //==================== 绑定死信队列 ====================
    @Bean
    public Binding deadLetterBinding(@Qualifier("deadLetterQueue") Queue deadLetterQueue,
                                     @Qualifier("deadLetterExchange") DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(deadLetterQueue).to(deadLetterExchange).with(DEAD_LETTER_ROUTING_KEY);
    }

}
