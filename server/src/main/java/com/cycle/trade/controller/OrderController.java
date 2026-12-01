package com.cycle.trade.controller;

import com.cycle.common.Audit;
import com.cycle.common.PageResult;
import com.cycle.common.Result;
import com.cycle.trade.dto.TradeDtos;
import com.cycle.trade.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tenant/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orderService;

    @GetMapping
    public Result<PageResult<Map<String, Object>>> page(@RequestParam(defaultValue = "1") long page,
                                                        @RequestParam(defaultValue = "10") long size,
                                                        @RequestParam(required = false) String status,
                                                        @RequestParam(required = false) String keyword,
                                                        @RequestParam(required = false) String type,
                                                        @RequestParam(required = false) Long collectorId,
                                                        @RequestParam(required = false) String startDate,
                                                        @RequestParam(required = false) String endDate) {
        return Result.ok(orderService.page(page, size, status, keyword, type, collectorId, startDate, endDate));
    }

    @GetMapping("/pool")
    public Result<List<Map<String, Object>>> pool() {
        return Result.ok(orderService.pool());
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(orderService.detail(id));
    }

    @PostMapping
    @Audit(module = "订单中心", action = "创建订单")
    public Result<Long> create(@Valid @RequestBody TradeDtos.OrderCreateReq req) {
        return Result.ok(orderService.create(req));
    }

    @PutMapping("/{id}/assign")
    @Audit(module = "订单中心", action = "指派回收员")
    public Result<Void> assign(@PathVariable Long id, @Valid @RequestBody TradeDtos.AssignReq req) {
        orderService.assign(id, req.getCollectorId());
        return Result.ok();
    }

    @PutMapping("/{id}/grab")
    @Audit(module = "调度中心", action = "抢单")
    public Result<Map<String, Object>> grab(@PathVariable Long id, @Valid @RequestBody TradeDtos.AssignReq req) {
        return Result.ok(orderService.grab(id, req.getCollectorId()));
    }

    @PutMapping("/{id}/status")
    @Audit(module = "订单中心", action = "流转订单")
    public Result<Void> action(@PathVariable Long id, @Valid @RequestBody TradeDtos.ActionReq req) {
        orderService.action(id, req.getAction(), req.getReason());
        return Result.ok();
    }

    @PostMapping("/{id}/weigh")
    @Audit(module = "计量质检", action = "提交称重结算")
    public Result<Map<String, Object>> weigh(@PathVariable Long id, @Valid @RequestBody TradeDtos.WeighReq req) {
        return Result.ok(orderService.weigh(id, req));
    }
}
