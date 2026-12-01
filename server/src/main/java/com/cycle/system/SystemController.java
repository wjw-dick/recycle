package com.cycle.system;

import com.cycle.base.entity.SysConfig;
import com.cycle.common.Audit;
import com.cycle.common.PageResult;
import com.cycle.common.Result;
import com.cycle.trade.entity.AuditLog;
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
@RequestMapping("/api/tenant/system")
@RequiredArgsConstructor
public class SystemController {
    private final SystemService systemService;

    @GetMapping("/configs")
    public Result<List<SysConfig>> configs() {
        return Result.ok(systemService.configs());
    }

    @PutMapping("/configs")
    @Audit(module = "系统配置", action = "保存系统参数")
    public Result<Void> saveConfigs(@RequestBody Map<String, String> values) {
        systemService.saveConfigs(values);
        return Result.ok();
    }

    @GetMapping("/users")
    public Result<PageResult<Map<String, Object>>> users(@RequestParam(defaultValue = "1") long page,
                                                         @RequestParam(defaultValue = "10") long size) {
        return Result.ok(systemService.users(page, size));
    }

    @PostMapping("/users")
    @Audit(module = "系统配置", action = "新增账号")
    public Result<Long> createUser(@RequestBody Map<String, Object> body) {
        return Result.ok(systemService.createUser(
                String.valueOf(body.get("username")),
                String.valueOf(body.get("password")),
                body.get("nickname") == null ? null : String.valueOf(body.get("nickname")),
                body.get("roleCode") == null ? "TENANT_ADMIN" : String.valueOf(body.get("roleCode")),
                body.get("stationId") == null ? null : Long.valueOf(String.valueOf(body.get("stationId")))));
    }

    @PutMapping("/users/{id}/status")
    @Audit(module = "系统配置", action = "变更账号状态")
    public Result<Void> updateUserStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        systemService.updateUserStatus(id, body.getOrDefault("status", 1));
        return Result.ok();
    }

    @GetMapping("/audits")
    public Result<PageResult<AuditLog>> audits(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "10") long size) {
        return Result.ok(systemService.audits(page, size));
    }

    @GetMapping("/tenant")
    public Result<Map<String, Object>> tenant() {
        return Result.ok(systemService.tenantInfo());
    }

    @PutMapping("/tenant")
    @Audit(module = "系统配置", action = "修改企业信息")
    public Result<Void> updateTenant(@RequestBody Map<String, String> body) {
        systemService.updateTenantProfile(body.get("name"), body.get("contact"), body.get("phone"));
        return Result.ok();
    }
}
