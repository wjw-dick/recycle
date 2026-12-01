package com.cycle.trade.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cycle.common.AuthContext;
import com.cycle.common.BizException;
import com.cycle.common.CodeGenerator;
import com.cycle.common.PageResult;
import com.cycle.trade.dto.TradeDtos;
import com.cycle.trade.entity.Batch;
import com.cycle.trade.entity.Customer;
import com.cycle.trade.entity.Inbound;
import com.cycle.trade.entity.Sales;
import com.cycle.trade.entity.Stock;
import com.cycle.trade.mapper.BatchMapper;
import com.cycle.trade.mapper.CustomerMapper;
import com.cycle.trade.mapper.InboundMapper;
import com.cycle.trade.mapper.SalesMapper;
import com.cycle.trade.mapper.StockMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StockService {
    private final StockMapper stockMapper;
    private final InboundMapper inboundMapper;
    private final BatchMapper batchMapper;
    private final SalesMapper salesMapper;
    private final CustomerMapper customerMapper;
    private final CodeGenerator codeGenerator;
    private final JdbcTemplate jdbcTemplate;

    public Map<String, Object> overview(Long stationId) {
        Long tenantId = AuthContext.tenantId();
        String where = stationId == null ? "" : " and station_id = " + stationId;
        Map<String, Object> summary = jdbcTemplate.queryForMap(
                "select coalesce(sum(in_weight),0) inWeight, coalesce(sum(packed_weight),0) packedWeight, " +
                        "coalesce(sum(out_weight),0) outWeight, coalesce(sum(available_weight),0) availableWeight, " +
                        "coalesce(sum(in_amount),0) inAmount from t_stock where tenant_id = ?" + where, tenantId);
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "select s.*, st.name station_name from t_stock s left join t_station st on st.id = s.station_id " +
                        "where s.tenant_id = ?" + where.replace("station_id", "s.station_id") + " order by s.available_weight desc", tenantId);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("summary", summary);
        m.put("rows", rows);
        return m;
    }

    public PageResult<Inbound> inbounds(long page, long size, String keyword) {
        LambdaQueryWrapper<Inbound> q = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            q.and(w -> w.like(Inbound::getInboundNo, keyword).or().like(Inbound::getSourceNo, keyword)
                    .or().like(Inbound::getCategoryName, keyword));
        }
        q.orderByDesc(Inbound::getCreatedAt);
        Page<Inbound> p = inboundMapper.selectPage(Page.of(page, size), q);
        return PageResult.of(p.getRecords(), p.getTotal(), page, size);
    }

    public PageResult<Map<String, Object>> batches(long page, long size, String status, Long stationId) {
        LambdaQueryWrapper<Batch> q = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) {
            q.eq(Batch::getStatus, status);
        }
        if (stationId != null) {
            q.eq(Batch::getStationId, stationId);
        }
        q.orderByDesc(Batch::getCreatedAt);
        Page<Batch> p = batchMapper.selectPage(Page.of(page, size), q);
        List<Map<String, Object>> records = p.getRecords().stream().map(b -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", b.getId());
            m.put("batchNo", b.getBatchNo());
            m.put("stationId", b.getStationId());
            m.put("categoryId", b.getCategoryId());
            m.put("categoryName", b.getCategoryName());
            m.put("weight", b.getWeight());
            m.put("soldWeight", b.getSoldWeight());
            m.put("remainingWeight", b.getWeight().subtract(b.getSoldWeight()));
            m.put("avgCost", b.getAvgCost());
            m.put("costAmount", b.getCostAmount());
            m.put("profitAmount", b.getProfitAmount());
            m.put("packer", b.getPacker());
            m.put("status", b.getStatus());
            m.put("createdAt", b.getCreatedAt());
            return m;
        }).toList();
        return PageResult.of(records, p.getTotal(), page, size);
    }

    @Transactional
    public Long pack(TradeDtos.PackReq req) {
        Stock stock = stockMapper.selectOne(new LambdaQueryWrapper<Stock>()
                .eq(Stock::getStationId, req.getStationId()).eq(Stock::getCategoryId, req.getCategoryId()));
        if (stock == null || stock.getAvailableWeight().compareTo(req.getWeight()) < 0) {
            throw new BizException(5001, "可用库存不足，无法打包");
        }
        if (req.getWeight().signum() <= 0) {
            throw new BizException(5002, "打包净重必须大于 0");
        }
        BigDecimal avgCost = stock.getAvgCost() == null ? BigDecimal.ZERO : stock.getAvgCost();
        BigDecimal cost = avgCost.multiply(req.getWeight()).setScale(2, RoundingMode.HALF_UP);
        Batch batch = new Batch();
        batch.setBatchNo(codeGenerator.monthly("PB", AuthContext.tenantId()));
        batch.setStationId(req.getStationId());
        batch.setCategoryId(req.getCategoryId());
        batch.setCategoryName(stock.getCategoryName());
        batch.setWeight(req.getWeight());
        batch.setSoldWeight(BigDecimal.ZERO);
        batch.setAvgCost(avgCost);
        batch.setCostAmount(cost);
        batch.setProfitAmount(BigDecimal.ZERO);
        batch.setPacker(StringUtils.hasText(req.getPacker()) ? req.getPacker() : AuthContext.get().getDisplayName());
        batch.setPhotos(req.getPhotos());
        batch.setStatus("OPEN");
        batch.setCreatedAt(LocalDateTime.now());
        batchMapper.insert(batch);

        stock.setAvailableWeight(stock.getAvailableWeight().subtract(req.getWeight()));
        stock.setPackedWeight(stock.getPackedWeight().add(req.getWeight()));
        stockMapper.updateById(stock);
        return batch.getId();
    }

    public PageResult<Map<String, Object>> sales(long page, long size, String keyword) {
        LambdaQueryWrapper<Sales> q = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            q.and(w -> w.like(Sales::getSalesNo, keyword).or().like(Sales::getCustomerName, keyword)
                    .or().like(Sales::getBatchNo, keyword));
        }
        q.orderByDesc(Sales::getCreatedAt);
        Page<Sales> p = salesMapper.selectPage(Page.of(page, size), q);
        List<Map<String, Object>> records = p.getRecords().stream().map(s -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", s.getId());
            m.put("salesNo", s.getSalesNo());
            m.put("customerName", s.getCustomerName());
            m.put("batchNo", s.getBatchNo());
            m.put("categoryName", s.getCategoryName());
            m.put("weight", s.getWeight());
            m.put("price", s.getPrice());
            m.put("amount", s.getAmount());
            m.put("freight", s.getFreight());
            m.put("costAmount", s.getCostAmount());
            m.put("profit", s.getProfit());
            m.put("status", s.getStatus());
            m.put("createdAt", s.getCreatedAt());
            return m;
        }).toList();
        return PageResult.of(records, p.getTotal(), page, size);
    }

    @Transactional
    public Long createSale(TradeDtos.SaleReq req) {
        Batch batch = batchMapper.selectById(req.getBatchId());
        if (batch == null) {
            throw new BizException(5003, "打包批次不存在");
        }
        BigDecimal remaining = batch.getWeight().subtract(batch.getSoldWeight());
        if (req.getWeight().signum() <= 0 || remaining.compareTo(req.getWeight()) < 0) {
            throw new BizException(5004, "批次可售重量不足");
        }
        Customer customer = customerMapper.selectById(req.getCustomerId());
        if (customer == null || customer.getStatus() == null || customer.getStatus() != 1) {
            throw new BizException(5005, "客户不可用");
        }
        BigDecimal amount = req.getWeight().multiply(req.getPrice()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal cost = batch.getAvgCost().multiply(req.getWeight()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal profit = amount.subtract(cost).subtract(req.getFreight()).setScale(2, RoundingMode.HALF_UP);

        Sales sale = new Sales();
        sale.setSalesNo(codeGenerator.daily("XS", AuthContext.tenantId()));
        sale.setCustomerId(customer.getId());
        sale.setCustomerName(customer.getName());
        sale.setStationId(batch.getStationId());
        sale.setBatchId(batch.getId());
        sale.setBatchNo(batch.getBatchNo());
        sale.setCategoryName(batch.getCategoryName());
        sale.setWeight(req.getWeight());
        sale.setPrice(req.getPrice());
        sale.setAmount(amount);
        sale.setFreight(req.getFreight() == null ? BigDecimal.ZERO : req.getFreight());
        sale.setCostAmount(cost);
        sale.setProfit(profit);
        sale.setStatus("SETTLED");
        sale.setSoldAt(LocalDateTime.now());
        sale.setCreatedAt(LocalDateTime.now());
        salesMapper.insert(sale);

        batch.setSoldWeight(batch.getSoldWeight().add(req.getWeight()));
        batch.setProfitAmount(batch.getProfitAmount().add(profit));
        batch.setStatus(batch.getSoldWeight().compareTo(batch.getWeight()) >= 0 ? "SOLD" : "PARTIAL");
        batchMapper.updateById(batch);

        Stock stock = stockMapper.selectOne(new LambdaQueryWrapper<Stock>()
                .eq(Stock::getStationId, batch.getStationId()).eq(Stock::getCategoryId, batch.getCategoryId()));
        if (stock != null) {
            stock.setOutWeight(stock.getOutWeight().add(req.getWeight()));
            stockMapper.updateById(stock);
        }
        return sale.getId();
    }

    public List<Customer> customers(String type) {
        return customerMapper.selectList(new LambdaQueryWrapper<Customer>()
                .eq(StringUtils.hasText(type), Customer::getType, type).orderByDesc(Customer::getCreatedAt));
    }

    public Long saveCustomer(TradeDtos.CustomerReq req, Long id) {
        Customer c = new Customer();
        c.setId(id);
        c.setName(req.getName());
        c.setType(req.getType());
        c.setCreditCode(req.getCreditCode());
        c.setContact(req.getContact());
        c.setPhone(req.getPhone());
        c.setAddress(req.getAddress());
        c.setSettleType(req.getSettleType());
        c.setCreditDays(req.getCreditDays());
        c.setCreditLimit(req.getCreditLimit());
        c.setStatus(req.getStatus());
        if (id == null) {
            c.setCreatedAt(LocalDateTime.now());
            customerMapper.insert(c);
        } else {
            customerMapper.updateById(c);
        }
        return c.getId();
    }

    public Map<String, Object> profitSummary() {
        Long tenantId = AuthContext.tenantId();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("summary", jdbcTemplate.queryForMap(
                "select coalesce(sum(amount),0) revenue, coalesce(sum(cost_amount),0) cost, coalesce(sum(freight),0) freight, " +
                        "coalesce(sum(profit),0) profit, count(*) orders from t_sales where tenant_id = ?", tenantId));
        m.put("byCategory", jdbcTemplate.queryForList(
                "select category_name name, sum(weight) weight, sum(amount) revenue, sum(cost_amount) cost, sum(profit) profit " +
                        "from t_sales where tenant_id = ? group by category_name order by profit desc", tenantId));
        m.put("byCustomer", jdbcTemplate.queryForList(
                "select customer_name name, sum(weight) weight, sum(amount) revenue, sum(profit) profit " +
                        "from t_sales where tenant_id = ? group by customer_name order by profit desc", tenantId));
        m.put("trend", jdbcTemplate.queryForList(
                "select date(created_at) date, sum(amount) revenue, sum(profit) profit from t_sales " +
                        "where tenant_id = ? and created_at >= date_sub(curdate(), interval 29 day) group by date(created_at) order by date", tenantId));
        return m;
    }

    public Map<String, Object> weighDiff() {
        Long tenantId = AuthContext.tenantId();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "select b.batch_no, b.category_name, b.weight pack_weight, b.sold_weight sold_weight, b.avg_cost, " +
                        "round(b.sold_weight - b.weight, 2) diff_weight, " +
                        "case when b.weight = 0 then 0 else round(abs(b.sold_weight - b.weight) / b.weight * 100, 2) end diff_rate, " +
                        "b.status from t_batch b where b.tenant_id = ? and b.status <> 'OPEN' order by b.created_at desc limit 100", tenantId);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("rows", rows);
        m.put("abnormalCount", rows.stream().filter(r -> new BigDecimal(String.valueOf(r.get("diff_rate"))).compareTo(new BigDecimal("2")) > 0).count());
        return m;
    }
}
