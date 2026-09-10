package com.pdd.constant;

public class RedisConstants {

    public static final String LOGIN_CODE_KEY = "sms:code:%s:%s";       // sms:code:{type}:{phone}
    public static final String LOGIN_CODE_LIMIT_KEY = "sms:code:limit:%s:%s"; // sms:code:limit:{type}:{phone}
    public static final long LOGIN_CODE_TTL = 300L;       // 验证码有效期
    public static final long LOGIN_CODE_RESEND_LIMIT = 60L; // 发送间隔限制（秒）

    public static final String TOKEN_KEY = "token:access:%s";  // token:access:{token} → userId（%s 填 token 本身，方便拦截器 O(1) 反查）
    public static final long TOKEN_TTL = 7200L;                 // 2小时（秒），每次请求由 RefreshInterceptor 刷新
    public static final String BANNED_USERS_KEY = "user:banned"; // 禁止登录用户

    public static final String CATEGORY_LIST_KEY = "category:list";  // 分类树缓存
    public static final long CATEGORY_LIST_TTL = 3600L;              // 1小时（秒）

    // ==================== 购物车 ====================
    public static final String CART_KEY = "cart:%s";                 // cart:{userId} → Hash, field=productId, value=CartItem JSON
    public static final String CART_SELECTED_KEY = "cart:selected:%s"; // cart:selected:{userId} → Set, 勾选的商品ID
    public static final String CART_GUEST_KEY = "cart:guest:%s";     // cart:guest:{deviceId} → Hash, 游客购物车（合并后删除）
    public static final long CART_TTL = 30 * 24 * 3600L;             // 30天（秒）

    // ==================== 收藏 ====================
    public static final String FAVORITE_KEY = "favorite:%s";             // favorite:{userId} → Set, 收藏的商品ID

    // ==================== 商品 ====================
    public static final String PRODUCT_DETAIL_KEY = "product:detail:%s";  // product:detail:{id}
    public static final String PRODUCT_LOCK_KEY = "product:lock:%s";      // product:lock:{id}  击穿锁
    public static final long PRODUCT_DETAIL_TTL = 1800L;                  // 30分钟
    public static final long PRODUCT_DETAIL_TTL_JITTER = 300L;            // TTL 随机偏移 ±5分钟，防雪崩
    public static final long PRODUCT_NULL_TTL = 60L;                      // 空值缓存 1分钟，防穿透

    // ==================== 秒杀 ====================
    public static final String FLASH_STOCK_KEY = "flash:stock:%s";        // flash:stock:{flashSaleId} → 剩余库存（SETNX 预热，Lua DECRBY 扣减）
    public static final String FLASH_INFO_KEY = "flash:info:%s";          // flash:info:{flashSaleId} → SeckillVO JSON（预热写入，下单读取，缺失时懒加载兜底）
    public static final String FLASH_ORDER_KEY = "flash:order:%s";        // flash:order:{flashSaleId} → Set, 已下单用户ID（Lua SADD 标记，防一人一单）
    public static final String FLASH_MSG_KEY = "flash:msg:%s";            // flash:msg:{messageId} → 消费幂等标记（防 MQ 重复投递）

    // ==================== 商品评价 ====================
    public static final String COMMENT_LIST_KEY = "comment:list:%s:%s:%s";   // comment:list:{productId}:{page}:{size} → 评价列表（不含回复）
    public static final String COMMENT_LOCK_KEY = "comment:lock:%s:%s:%s";   // comment:lock:{productId}:{page}:{size}  击穿锁
    public static final long COMMENT_LIST_TTL = 1800L;                       // 30分钟
    public static final long COMMENT_LIST_TTL_JITTER = 300L;                 // TTL 随机偏移 ±5分钟，防雪崩
    public static final long COMMENT_NULL_TTL = 60L;                         // 空值缓存 1分钟，防穿透
}
