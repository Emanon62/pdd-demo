package com.pdd.service;

import com.pdd.dto.SeckillDTO;
import com.pdd.entity.SeckillMessage;
import com.pdd.result.Result;
import com.pdd.vo.SeckillVO;

import java.util.List;

public interface SeckillUserService {

    /**
     * 查询秒杀专区列表
     */
    Result<List<SeckillVO>> getSeckillList();
    /**
     * 秒杀下单接口
     */
    Result<Void> seckillVoucher(SeckillDTO seckillDTO);

    /**
     * 创建秒杀订单（加锁后执行，防超卖 + 防重复）
     */
//    Result createVoucherOrder(SeckillDTO seckillDTO);

    Result createVoucherOrderMq(SeckillMessage message);
}


