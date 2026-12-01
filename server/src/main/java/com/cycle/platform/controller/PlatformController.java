package com.cycle.platform.controller;

import com.cycle.common.Audit;
import com.cycle.common.PageResult;
import com.cycle.common.Result;
import com.cycle.platform.dto.PlatformDtos;
import com.cycle.platform.entity.PlatformAnnouncement;
import com.cycle.platform.entity.PlatformPlan;
import com.cycle.platform.service.PlatformService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/platform")
@RequiredArgsConstructor
public class PlatformController {
    private final PlatformService platformService;

    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        return Result.ok(platformService.dashboard());
    }

    @GetMapping("/tenants")
    public Result<PageResult<Map<String, Object>>> tenants(@RequestParam(defaultValue = "1") long page,
                                                           @RequestParam(defaultValue = "10") long size,
                                                           @RequestParam(required = false) String status,
                                                           @RequestParam(required = false) String keyword) {
        return Result.ok(platformService.tenantPage(page, size, status, keyword));
    }

    @GetMapping("/tenants/{id}")
    public Result<Map<String, Object>> tenantDetail(@PathVariable Long id) {
        return Result.ok(platformService.tenantDetail(id));
    }

    @PostMapping("/tenants")
    @Audit(module = "租户管理", action = "开通租户")
    public Result<Long> createTenant(@Valid @RequestBody PlatformDtos.TenantCreateReq req) {
        return Result.ok(platformService.createTenant(req));
    }

    @PutMapping("/tenants/{id}/status")
    @Audit(module = "租户管理", action = "变更状态")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestBody PlatformDtos.TenantStatusReq req) {
        platformService.updateStatus(id, req.getStatus(), req.getReason());
        return Result.ok();
    }

    @PutMapping("/tenants/{id}/renew")
    @Audit(module = "租户管理", action = "续期")
    public Result<Void> renew(@PathVariable Long id, @Valid @RequestBody PlatformDtos.RenewReq req) {
        platformService.renew(id, req.getMonths());
        return Result.ok();
    }

    @PutMapping("/tenants/{id}/reset-password")
    @Audit(module = "租户管理", action = "重置管理员密码")
    public Result<Void> resetPassword(@PathVariable Long id, @Valid @RequestBody PlatformDtos.ResetPwdReq req) {
        platformService.resetPassword(id, req.getNewPassword());
        return Result.ok();
    }

    @GetMapping("/plans")
    public Result<List<PlatformPlan>> plans() {
        return Result.ok(platformService.plans());
    }

    @PostMapping("/plans")
    @Audit(module = "套餐管理", action = "保存套餐")
    public Result<Long> savePlan(@RequestBody PlatformPlan plan) {
        return Result.ok(platformService.savePlan(plan));
    }

    @DeleteMapping("/plans/{id}")
    @Audit(module = "套餐管理", action = "删除套餐")
    public Result<Void> deletePlan(@PathVariable Long id) {
        platformService.deletePlan(id);
        return Result.ok();
    }

    @GetMapping("/bills")
    public Result<PageResult<Map<String, Object>>> bills(@RequestParam(defaultValue = "1") long page,
                                                         @RequestParam(defaultValue = "10") long size,
                                                         @RequestParam(required = false) String status,
                                                         @RequestParam(required = false) String keyword) {
        return Result.ok(platformService.billPage(page, size, status, keyword));
    }

    @PostMapping("/bills/generate")
    @Audit(module = "账单与收款", action = "生成账单")
    public Result<Integer> generateBills(@RequestBody(required = false) PlatformDtos.BillGenerateReq req) {
        return Result.ok(platformService.generateBills(req == null ? null : req.getPeriod()));
    }

    @PutMapping("/bills/{id}/pay")
    @Audit(module = "账单与收款", action = "登记收款")
    public Result<Void> payBill(@PathVariable Long id, @RequestBody(required = false) PlatformDtos.BillPayReq req) {
        platformService.payBill(id, req == null ? "对公转账" : req.getPayMethod());
        return Result.ok();
    }

    @PutMapping("/bills/{id}/void")
    @Audit(module = "账单与收款", action = "作废账单")
    public Result<Void> voidBill(@PathVariable Long id) {
        platformService.voidBill(id);
        return Result.ok();
    }

    @GetMapping("/quotas")
    public Result<List<Map<String, Object>>> quotas() {
        return Result.ok(platformService.quotas());
    }

    @GetMapping("/announcements")
    public Result<PageResult<PlatformAnnouncement>> announcements(@RequestParam(defaultValue = "1") long page,
                                                                  @RequestParam(defaultValue = "10") long size) {
        return Result.ok(platformService.announcementPage(page, size));
    }

    @PostMapping("/announcements")
    @Audit(module = "平台公告", action = "保存公告")
    public Result<Long> saveAnnouncement(@RequestBody PlatformAnnouncement announcement) {
        return Result.ok(platformService.saveAnnouncement(announcement));
    }

    @DeleteMapping("/announcements/{id}")
    @Audit(module = "平台公告", action = "删除公告")
    public Result<Void> deleteAnnouncement(@PathVariable Long id) {
        platformService.deleteAnnouncement(id);
        return Result.ok();
    }

    @GetMapping("/audits")
    public Result<PageResult<Map<String, Object>>> audits(@RequestParam(defaultValue = "1") long page,
                                                          @RequestParam(defaultValue = "10") long size,
                                                          @RequestParam(required = false) String keyword) {
        return Result.ok(platformService.audits(page, size, keyword));
    }
}
