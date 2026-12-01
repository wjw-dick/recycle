package com.cycle.trade.controller;

import com.cycle.common.Audit;
import com.cycle.common.PageResult;
import com.cycle.common.Result;
import com.cycle.trade.dto.TradeDtos;
import com.cycle.trade.entity.WalletTxn;
import com.cycle.trade.service.SettlementService;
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

import java.util.Map;

@RestController
@RequestMapping("/api/tenant")
@RequiredArgsConstructor
public class SettlementController {
    private final SettlementService settlementService;

    @GetMapping("/wallets")
    public Result<PageResult<Map<String, Object>>> wallets(@RequestParam(defaultValue = "1") long page,
                                                           @RequestParam(defaultValue = "10") long size,
                                                           @RequestParam(required = false) String ownerType,
                                                           @RequestParam(required = false) String keyword) {
        return Result.ok(settlementService.wallets(page, size, ownerType, keyword));
    }

    @GetMapping("/wallets/{id}/transactions")
    public Result<PageResult<WalletTxn>> transactions(@PathVariable Long id,
                                                      @RequestParam(defaultValue = "1") long page,
                                                      @RequestParam(defaultValue = "10") long size) {
        return Result.ok(settlementService.transactions(id, page, size));
    }

    @PostMapping("/wallets/{id}/adjust")
    @Audit(module = "结算中心", action = "钱包调账")
    public Result<Void> adjust(@PathVariable Long id, @Valid @RequestBody TradeDtos.AdjustReq req) {
        settlementService.adjust(id, req.getAmount(), req.getRemark());
        return Result.ok();
    }

    @PostMapping("/withdrawals/apply")
    @Audit(module = "结算中心", action = "申请提现")
    public Result<Void> apply(@Valid @RequestBody TradeDtos.WithdrawApplyReq req) {
        settlementService.applyWithdraw(req);
        return Result.ok();
    }

    @GetMapping("/withdrawals")
    public Result<PageResult<Map<String, Object>>> withdrawals(@RequestParam(defaultValue = "1") long page,
                                                               @RequestParam(defaultValue = "10") long size,
                                                               @RequestParam(required = false) String status) {
        return Result.ok(settlementService.withdrawals(page, size, status));
    }

    @PutMapping("/withdrawals/{id}/approve")
    @Audit(module = "结算中心", action = "提现打款")
    public Result<Void> approve(@PathVariable Long id) {
        settlementService.approveWithdraw(id);
        return Result.ok();
    }

    @PutMapping("/withdrawals/{id}/reject")
    @Audit(module = "结算中心", action = "驳回提现")
    public Result<Void> reject(@PathVariable Long id, @RequestBody Map<String, String> body) {
        settlementService.rejectWithdraw(id, body.getOrDefault("reason", "审核不通过"));
        return Result.ok();
    }
}
