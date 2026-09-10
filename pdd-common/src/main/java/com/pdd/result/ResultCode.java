package com.pdd.result;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ResultCode {

    SUCCESS(200, "success"),
    BAD_REQUEST(400, "参数错误"),
    UNAUTHORIZED(401, "未登录或Token已过期"),
    FORBIDDEN(403, "无权限"),
    NOT_FOUND(404, "资源不存在"),
    CONFLICT(409, "业务冲突"),
    TOO_MANY_REQUESTS(429, "请求过于频繁"),
    INTERNAL_ERROR(500, "服务器内部错误"),
    ADDRESS_COUNT_ERROR(400, "用户地址数量不能超过四条"),
    SECKILL_NOT_STARTED(409, "秒杀活动未开启"),
    SECKILL_EXPIRED(409,"秒杀活动已过期"),
    SECKILL_OUT_OF_STOCK(409, "秒杀库存不足"),
    Dont_REPEAT_ORDER(409, "请不要重复下单"),
    EXISTS_PRODUCT(409, "分类下存在商品，请先删除或迁移商品"),
    BUSY(409, "没有拿到锁，稍后重试");
    private final int code;
    private final String message;
}
