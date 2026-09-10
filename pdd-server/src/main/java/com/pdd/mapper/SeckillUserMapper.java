package com.pdd.mapper;

import com.pdd.entity.Seckill;
import com.pdd.vo.SeckillVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SeckillUserMapper {

    /**
     * 查询启用状态的秒杀活动列表（JOIN 商品表拿详情）
     */
    List<SeckillVO> selectActiveList();

    /**
     * 根据ID查询秒杀活动
     */
    Seckill selectById(Long id);

    /**
     * 扣减秒杀库存（返回影响行数，0 表示库存不足）
     */
    int updateStock(@Param("id") Long id, @Param("quantity") Integer quantity);

    /**
     * 回补秒杀库存（订单取消时恢复）
     */
    int increaseStock(@Param("id") Long id, @Param("quantity") Integer quantity);

    /**
     * 根据ID查询秒杀活动详情（JOIN 商品表，用于创建秒杀订单快照）
     */
    SeckillVO selectDetailById(Long id);
}