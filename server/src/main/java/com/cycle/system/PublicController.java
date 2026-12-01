package com.cycle.system;

import com.cycle.common.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicController {
    private final SystemService systemService;

    @GetMapping("/tenant/{tenantCode}")
    public Result<Map<String, Object>> tenant(@PathVariable String tenantCode) {
        return Result.ok(systemService.publicTenant(tenantCode));
    }

    @GetMapping("/health")
    public Result<String> health() {
        return Result.ok("UP");
    }
}
