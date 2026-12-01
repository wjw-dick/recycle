package com.cycle.trade.controller;

import com.cycle.common.Result;
import com.cycle.trade.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/tenant/reports")
@RequiredArgsConstructor
public class ReportController {
    private final ReportService reportService;

    @GetMapping("/daily")
    public Result<Map<String, Object>> daily(@RequestParam(required = false) String startDate,
                                             @RequestParam(required = false) String endDate) {
        return Result.ok(reportService.daily(startDate, endDate));
    }

    @GetMapping("/collector")
    public Result<Map<String, Object>> collector(@RequestParam(required = false) String startDate,
                                                 @RequestParam(required = false) String endDate) {
        return Result.ok(reportService.collector(startDate, endDate));
    }

    @GetMapping("/category")
    public Result<Map<String, Object>> category(@RequestParam(required = false) String startDate,
                                                @RequestParam(required = false) String endDate) {
        return Result.ok(reportService.category(startDate, endDate));
    }
}
