package com.cycle.trade.controller;

import com.cycle.common.Audit;
import com.cycle.common.PageResult;
import com.cycle.common.Result;
import com.cycle.trade.dto.TradeDtos;
import com.cycle.trade.entity.Customer;
import com.cycle.trade.entity.Inbound;
import com.cycle.trade.service.StockService;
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
@RequestMapping("/api/tenant")
@RequiredArgsConstructor
public class StockController {
    private final StockService stockService;

    @GetMapping("/inventory")
    public Result<Map<String, Object>> inventory(@RequestParam(required = false) Long stationId) {
        return Result.ok(stockService.overview(stationId));
    }

    @GetMapping("/inbounds")
    public Result<PageResult<Inbound>> inbounds(@RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "10") long size,
                                                @RequestParam(required = false) String keyword) {
        return Result.ok(stockService.inbounds(page, size, keyword));
    }

    @GetMapping("/batches")
    public Result<PageResult<Map<String, Object>>> batches(@RequestParam(defaultValue = "1") long page,
                                                           @RequestParam(defaultValue = "10") long size,
                                                           @RequestParam(required = false) String status,
                                                           @RequestParam(required = false) Long stationId) {
        return Result.ok(stockService.batches(page, size, status, stationId));
    }

    @PostMapping("/batches")
    @Audit(module = "库存中心", action = "打包生成批次")
    public Result<Long> pack(@Valid @RequestBody TradeDtos.PackReq req) {
        return Result.ok(stockService.pack(req));
    }

    @GetMapping("/sales")
    public Result<PageResult<Map<String, Object>>> sales(@RequestParam(defaultValue = "1") long page,
                                                         @RequestParam(defaultValue = "10") long size,
                                                         @RequestParam(required = false) String keyword) {
        return Result.ok(stockService.sales(page, size, keyword));
    }

    @PostMapping("/sales")
    @Audit(module = "销售出货", action = "创建销售单")
    public Result<Long> createSale(@Valid @RequestBody TradeDtos.SaleReq req) {
        return Result.ok(stockService.createSale(req));
    }

    @GetMapping("/profit")
    public Result<Map<String, Object>> profit() {
        return Result.ok(stockService.profitSummary());
    }

    @GetMapping("/weigh-diff")
    public Result<Map<String, Object>> weighDiff() {
        return Result.ok(stockService.weighDiff());
    }

    @GetMapping("/customers")
    public Result<List<Customer>> customers(@RequestParam(required = false) String type) {
        return Result.ok(stockService.customers(type));
    }

    @PostMapping("/customers")
    @Audit(module = "客户管理", action = "保存客户")
    public Result<Long> saveCustomer(@Valid @RequestBody TradeDtos.CustomerReq req) {
        return Result.ok(stockService.saveCustomer(req, null));
    }

    @PutMapping("/customers/{id}")
    @Audit(module = "客户管理", action = "编辑客户")
    public Result<Long> updateCustomer(@PathVariable Long id, @Valid @RequestBody TradeDtos.CustomerReq req) {
        return Result.ok(stockService.saveCustomer(req, id));
    }
}
