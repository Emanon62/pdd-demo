package com.pdd.controller.user;

import com.pdd.dto.SeckillDTO;
import com.pdd.result.Result;
import com.pdd.service.SeckillUserService;
import com.pdd.vo.SeckillVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/user/seckill")
@Tag(name = "用户秒杀管理", description = "用户秒杀管理相关接口")

public class SeckillUserController {

    @Autowired
    private SeckillUserService seckillUserService;

    /**
     * 查询秒杀专区列表
     */
    @GetMapping("/list")
    @Operation(summary = "查询秒杀专区列表")
    public Result<List<SeckillVO>> list() {
        log.info("查询秒杀专区列表");
        return seckillUserService.getSeckillList();
    }
    /**
     * 秒杀下单接口
     */
    @PostMapping("/order")
    @Operation(summary = "秒杀下单接口")
    public Result<Void> seckillVoucher(@RequestBody SeckillDTO seckillDTO) {
        log.info("秒杀下单接口", seckillDTO);
        return seckillUserService.seckillVoucher(seckillDTO);
    }
}
