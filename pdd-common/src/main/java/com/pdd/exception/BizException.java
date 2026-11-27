package com.pdd.exception;

/**
 * 业务异常：消息内容合法但业务规则不允许（如不是好友、已被拉黑）。
 * 与系统异常区分开，消费端据此决定是「ack + 提示用户」还是「nack + 进死信队列」。
 */
public class BizException extends RuntimeException {

    public BizException(String message) {
        super(message);
    }
}
