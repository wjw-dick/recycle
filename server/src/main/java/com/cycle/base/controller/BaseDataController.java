package com.cycle.base.controller;

import com.cycle.base.dto.BaseDtos;
import com.cycle.base.entity.Category;
import com.cycle.base.entity.Collector;
import com.cycle.base.entity.Station;
import com.cycle.base.service.BaseDataService;
import com.cycle.common.Audit;
import com.cycle.common.PageResult;
import com.cycle.common.Result;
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
@RequestMapping("/api/tenant")
@RequiredArgsConstructor
public class BaseDataController {
    private final BaseDataService baseDataService;

    @GetMapping("/categories")
    public Result<List<Map<String, Object>>> categories() {
        return Result.ok(baseDataService.categoryTree());
    }

    @PostMapping("/categories")
    @Audit(module = "品类与价格", action = "保存品类")
    public Result<Long> saveCategory(@RequestBody Category category) {
        return Result.ok(baseDataService.saveCategory(category));
    }

    @DeleteMapping("/categories/{id}")
    @Audit(module = "品类与价格", action = "删除品类")
    public Result<Void> deleteCategory(@PathVariable Long id) {
        baseDataService.deleteCategory(id);
        return Result.ok();
    }

    @GetMapping("/prices")
    public Result<List<Map<String, Object>>> prices(@RequestParam(required = false) Long stationId) {
        return Result.ok(baseDataService.prices(stationId));
    }

    @PostMapping("/prices")
    @Audit(module = "品类与价格", action = "批量调价")
    public Result<Integer> savePrices(@Valid @RequestBody BaseDtos.PriceBatchReq req) {
        return Result.ok(baseDataService.savePrices(req));
    }

    @GetMapping("/prices/versions")
    public Result<List<Map<String, Object>>> priceVersions() {
        return Result.ok(baseDataService.priceVersions());
    }

    @GetMapping("/stations")
    public Result<List<Station>> stations() {
        return Result.ok(baseDataService.stations());
    }

    @PostMapping("/stations")
    @Audit(module = "站点与设备", action = "新增站点")
    public Result<Long> createStation(@Valid @RequestBody BaseDtos.StationReq req) {
        return Result.ok(baseDataService.saveStation(req, null));
    }

    @PutMapping("/stations/{id}")
    @Audit(module = "站点与设备", action = "编辑站点")
    public Result<Long> updateStation(@PathVariable Long id, @Valid @RequestBody BaseDtos.StationReq req) {
        return Result.ok(baseDataService.saveStation(req, id));
    }

    @GetMapping("/members")
    public Result<PageResult<Map<String, Object>>> members(@RequestParam(defaultValue = "1") long page,
                                                           @RequestParam(defaultValue = "10") long size,
                                                           @RequestParam(required = false) String keyword) {
        return Result.ok(baseDataService.memberPage(page, size, keyword));
    }

    @PostMapping("/members")
    @Audit(module = "会员管理", action = "新增会员")
    public Result<Long> createMember(@Valid @RequestBody BaseDtos.MemberReq req) {
        return Result.ok(baseDataService.saveMember(req));
    }

    @PutMapping("/members/{id}/status")
    @Audit(module = "会员管理", action = "变更会员状态")
    public Result<Void> updateMemberStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        baseDataService.updateMemberStatus(id, body.getOrDefault("status", "NORMAL"));
        return Result.ok();
    }

    @GetMapping("/collectors")
    public Result<List<Map<String, Object>>> collectors() {
        return Result.ok(baseDataService.collectors());
    }

    @PostMapping("/collectors")
    @Audit(module = "回收员管理", action = "新增回收员")
    public Result<Long> createCollector(@Valid @RequestBody BaseDtos.CollectorReq req) {
        return Result.ok(baseDataService.saveCollector(req, null));
    }

    @PutMapping("/collectors/{id}")
    @Audit(module = "回收员管理", action = "编辑回收员")
    public Result<Long> updateCollector(@PathVariable Long id, @Valid @RequestBody BaseDtos.CollectorReq req) {
        return Result.ok(baseDataService.saveCollector(req, id));
    }

    @PutMapping("/collectors/{id}/status")
    @Audit(module = "回收员管理", action = "变更回收员状态")
    public Result<Void> updateCollectorStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        baseDataService.updateCollectorStatus(id, body.getOrDefault("status", 1));
        return Result.ok();
    }

    @GetMapping("/options")
    public Result<Map<String, Object>> options() {
        return Result.ok(baseDataService.options());
    }
}
