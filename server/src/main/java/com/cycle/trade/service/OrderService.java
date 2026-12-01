package com.cycle.trade.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cycle.base.entity.Category;
import com.cycle.base.entity.Collector;
import com.cycle.base.entity.Member;
import com.cycle.base.entity.Price;
import com.cycle.base.entity.Station;
import com.cycle.base.mapper.CategoryMapper;
import com.cycle.base.mapper.CollectorMapper;
import com.cycle.base.mapper.MemberMapper;
import com.cycle.base.mapper.PriceMapper;
import com.cycle.base.mapper.StationMapper;
import com.cycle.common.AuthContext;
import com.cycle.common.BizException;
import com.cycle.common.CodeGenerator;
import com.cycle.common.PageResult;
import com.cycle.trade.dto.TradeDtos;
import com.cycle.trade.entity.Inbound;
import com.cycle.trade.entity.Order;
import com.cycle.trade.entity.OrderItem;
import com.cycle.trade.entity.Stock;
import com.cycle.trade.entity.Wallet;
import com.cycle.trade.entity.WalletTxn;
import com.cycle.trade.entity.Weighing;
import com.cycle.trade.mapper.InboundMapper;
import com.cycle.trade.mapper.OrderItemMapper;
import com.cycle.trade.mapper.OrderMapper;
import com.cycle.trade.mapper.StockMapper;
import com.cycle.trade.mapper.WalletMapper;
import com.cycle.trade.mapper.WalletTxnMapper;
import com.cycle.trade.mapper.WeighingMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final WeighingMapper weighingMapper;
    private final CategoryMapper categoryMapper;
    private final PriceMapper priceMapper;
    private final StationMapper stationMapper;
    private final MemberMapper memberMapper;
    private final CollectorMapper collectorMapper;
    private final WalletMapper walletMapper;
    private final WalletTxnMapper walletTxnMapper;
    private final StockMapper stockMapper;
    private final InboundMapper inboundMapper;
    private final CodeGenerator codeGenerator;
    private final ObjectMapper objectMapper;
    private final JdbcTemplate jdbcTemplate;

    @Transactional
    public Long create(TradeDtos.OrderCreateReq req) {
        Long tenantId = AuthContext.tenantId();
        checkTenantWritable(tenantId);
        Long stationId = req.getStationId();
        if (stationId == null) {
            stationId = jdbcTemplate.query("select id from t_station where tenant_id = ? order by id limit 1",
                    rs -> rs.next() ? rs.getLong(1) : null, tenantId);
        }
        if (stationId == null) {
            throw new BizException(3001, "请先配置站点");
        }
        Member member = req.getMemberId() == null ? null : memberMapper.selectById(req.getMemberId());
        List<Map<String, Object>> snapshot = new ArrayList<>();
        BigDecimal estTotal = BigDecimal.ZERO;
        List<OrderItem> items = new ArrayList<>();
        for (TradeDtos.OrderItemReq itemReq : req.getItems()) {
            Category category = categoryMapper.selectById(itemReq.getCategoryId());
            if (category == null || category.getParentId() == null || category.getParentId() == 0) {
                throw new BizException(3002, "品类不存在或不是可回收细类");
            }
            if (category.getStatus() == null || category.getStatus() != 1) {
                throw new BizException(3003, "品类【" + category.getName() + "】已停用");
            }
            if (category.getHazmat() != null && category.getHazmat() == 1) {
                throw new BizException(3004, "【" + category.getName() + "】属于危险废物，平台不提供回收服务");
            }
            BigDecimal price = resolvePrice(tenantId, stationId, category.getId());
            if (price == null) {
                throw new BizException(3005, "品类【" + category.getName() + "】未配置价格");
            }
            Map<String, Object> snap = new LinkedHashMap<>();
            snap.put("categoryId", category.getId());
            snap.put("categoryName", category.getName());
            snap.put("unit", category.getUnit());
            snap.put("price", price);
            snapshot.add(snap);

            OrderItem item = new OrderItem();
            item.setCategoryId(category.getId());
            item.setCategoryName(category.getName());
            item.setUnit(category.getUnit());
            item.setPrice(price);
            item.setEstimatedWeight(itemReq.getEstimatedWeight() == null ? BigDecimal.ZERO : itemReq.getEstimatedWeight());
            item.setWeight(BigDecimal.ZERO);
            item.setTareWeight(BigDecimal.ZERO);
            item.setNetWeight(BigDecimal.ZERO);
            item.setDeductRate(BigDecimal.ZERO);
            item.setAmount(BigDecimal.ZERO);
            item.setStatus("PENDING");
            items.add(item);
            estTotal = estTotal.add(item.getEstimatedWeight());
        }
        Order order = new Order();
        order.setOrderNo(codeGenerator.daily(prefix(req.getType()), tenantId));
        order.setType(req.getType() == null ? "HOME" : req.getType());
        order.setMemberId(req.getMemberId());
        order.setStationId(stationId);
        order.setContact(StringUtils.hasText(req.getContact()) ? req.getContact() : (member == null ? null : member.getNickname()));
        order.setPhone(StringUtils.hasText(req.getPhone()) ? req.getPhone() : (member == null ? null : member.getPhone()));
        order.setAddress(req.getAddress());
        if (StringUtils.hasText(req.getAppointmentStart())) {
            try {
                order.setAppointmentStart(LocalDateTime.parse(req.getAppointmentStart().replace(" ", "T")));
            } catch (Exception ignored) {
            }
        }
        order.setStatus("PENDING_ASSIGN");
        order.setItemCount(items.size());
        order.setEstWeight(estTotal);
        order.setTotalWeight(BigDecimal.ZERO);
        order.setTotalAmount(BigDecimal.ZERO);
        order.setPriceSnapshot(toJson(Map.of("expireMinutes", 30, "items", snapshot)));
        order.setRemark(req.getRemark());
        order.setSource("ADMIN");
        order.setVersion(0);
        order.setCreatedAt(LocalDateTime.now());
        orderMapper.insert(order);
        for (OrderItem item : items) {
            item.setOrderId(order.getId());
            orderItemMapper.insert(item);
        }
        return order.getId();
    }

    public PageResult<Map<String, Object>> page(long page, long size, String status, String keyword,
                                                String type, Long collectorId, String startDate, String endDate) {
        LambdaQueryWrapper<Order> q = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) {
            q.eq(Order::getStatus, status);
        }
        if (StringUtils.hasText(type)) {
            q.eq(Order::getType, type);
        }
        if (collectorId != null) {
            q.eq(Order::getCollectorId, collectorId);
        }
        if (StringUtils.hasText(keyword)) {
            q.and(w -> w.like(Order::getOrderNo, keyword).or().like(Order::getPhone, keyword)
                    .or().like(Order::getContact, keyword).or().like(Order::getAddress, keyword));
        }
        if (StringUtils.hasText(startDate)) {
            q.ge(Order::getCreatedAt, startDate + " 00:00:00");
        }
        if (StringUtils.hasText(endDate)) {
            q.le(Order::getCreatedAt, endDate + " 23:59:59");
        }
        q.orderByDesc(Order::getCreatedAt);
        Page<Order> p = orderMapper.selectPage(Page.of(page, size), q);
        Map<Long, String> stations = nameMap(stationMapper.selectList(null), Station::getId, Station::getName);
        Map<Long, String> collectors = nameMap(collectorMapper.selectList(null), Collector::getId, Collector::getName);
        Map<Long, String> members = new HashMap<>();
        memberMapper.selectList(null).forEach(m -> members.put(m.getId(), m.getNickname()));
        List<Map<String, Object>> records = p.getRecords().stream().map(o -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", o.getId());
            m.put("orderNo", o.getOrderNo());
            m.put("type", o.getType());
            m.put("memberName", members.get(o.getMemberId()));
            m.put("stationName", stations.getOrDefault(o.getStationId(), "-"));
            m.put("collectorName", collectors.get(o.getCollectorId()));
            m.put("contact", o.getContact());
            m.put("phone", o.getPhone());
            m.put("address", o.getAddress());
            m.put("status", o.getStatus());
            m.put("itemCount", o.getItemCount());
            m.put("estWeight", o.getEstWeight());
            m.put("totalWeight", o.getTotalWeight());
            m.put("totalAmount", o.getTotalAmount());
            m.put("appointmentStart", o.getAppointmentStart());
            m.put("createdAt", o.getCreatedAt());
            m.put("completedAt", o.getCompletedAt());
            return m;
        }).toList();
        return PageResult.of(records, p.getTotal(), page, size);
    }

    public Map<String, Object> detail(Long id) {
        Order order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException(3006, "订单不存在");
        }
        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, id));
        List<Weighing> weighings = weighingMapper.selectList(new LambdaQueryWrapper<Weighing>()
                .eq(Weighing::getOrderId, id).orderByDesc(Weighing::getId));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("order", order);
        m.put("items", items);
        m.put("weighings", weighings);
        Station station = order.getStationId() == null ? null : stationMapper.selectById(order.getStationId());
        Collector collector = order.getCollectorId() == null ? null : collectorMapper.selectById(order.getCollectorId());
        Member member = order.getMemberId() == null ? null : memberMapper.selectById(order.getMemberId());
        m.put("stationName", station == null ? "-" : station.getName());
        m.put("collectorName", collector == null ? null : collector.getName());
        m.put("collectorPhone", collector == null ? null : collector.getPhone());
        m.put("memberName", member == null ? null : member.getNickname());
        return m;
    }

    public void assign(Long id, Long collectorId) {
        Order order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException(3006, "订单不存在");
        }
        if (!List.of("PENDING_ASSIGN", "ACCEPTED").contains(order.getStatus())) {
            throw new BizException(3007, "当前状态不可改派");
        }
        Collector collector = collectorMapper.selectById(collectorId);
        if (collector == null || collector.getStatus() == null || collector.getStatus() != 1) {
            throw new BizException(3008, "回收员不可用");
        }
        order.setCollectorId(collectorId);
        order.setStatus("ACCEPTED");
        order.setAcceptedAt(LocalDateTime.now());
        orderMapper.updateById(order);
    }

    public Map<String, Object> grab(Long id, Long collectorId) {
        int updated = jdbcTemplate.update(
                "update t_order set collector_id = ?, status = 'ACCEPTED', accepted_at = now(), version = version + 1 " +
                        "where id = ? and tenant_id = ? and status = 'PENDING_ASSIGN' and collector_id is null",
                collectorId, id, AuthContext.tenantId());
        if (updated == 0) {
            throw new BizException(3009, "手慢了，该订单已被接走");
        }
        return detail(id);
    }

    public void action(Long id, String action, String reason) {
        Order order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException(3006, "订单不存在");
        }
        String status = order.getStatus();
        switch (action) {
            case "ACCEPT" -> {
                require(status, "PENDING_ASSIGN");
                if (order.getCollectorId() == null) {
                    throw new BizException(3010, "请先指派回收员");
                }
                order.setStatus("ACCEPTED");
                order.setAcceptedAt(LocalDateTime.now());
            }
            case "DEPART" -> {
                require(status, "ACCEPTED");
                order.setStatus("DEPARTED");
            }
            case "ARRIVE" -> {
                require(status, "DEPARTED");
                order.setStatus("ARRIVED");
            }
            case "START_WEIGH" -> {
                require(status, "ARRIVED");
                order.setStatus("WEIGHING");
            }
            case "CANCEL" -> {
                if (!List.of("PENDING_ASSIGN", "ACCEPTED", "DEPARTED").contains(status)) {
                    throw new BizException(3011, "当前状态不可取消");
                }
                order.setStatus("CANCELLED");
                order.setCancelReason(reason == null ? "管理员取消" : reason);
            }
            default -> throw new BizException(3012, "不支持的操作");
        }
        orderMapper.updateById(order);
    }

    @Transactional
    public Map<String, Object> weigh(Long id, TradeDtos.WeighReq req) {
        Long tenantId = AuthContext.tenantId();
        checkTenantWritable(tenantId);
        Order order = orderMapper.selectById(id);
        if (order == null) {
            throw new BizException(3006, "订单不存在");
        }
        if (!List.of("ARRIVED", "WEIGHING").contains(order.getStatus())) {
            throw new BizException(3013, "订单当前状态不可称重");
        }
        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, id));
        Map<Long, OrderItem> itemMap = new HashMap<>();
        items.forEach(i -> itemMap.put(i.getId(), i));
        BigDecimal totalWeight = BigDecimal.ZERO;
        BigDecimal totalAmount = BigDecimal.ZERO;
        List<OrderItem> changed = new ArrayList<>();
        for (TradeDtos.WeighItemReq wi : req.getItems()) {
            OrderItem item = itemMap.get(wi.getItemId());
            if (item == null) {
                throw new BizException(3014, "称重明细与订单不匹配");
            }
            BigDecimal gross = wi.getGrossWeight() == null ? BigDecimal.ZERO : wi.getGrossWeight();
            BigDecimal tare = wi.getTareWeight() == null ? BigDecimal.ZERO : wi.getTareWeight();
            if (gross.signum() <= 0 || tare.signum() < 0 || gross.compareTo(tare) <= 0) {
                throw new BizException(3015, "毛重必须大于皮重");
            }
            BigDecimal net = gross.subtract(tare).setScale(2, RoundingMode.HALF_UP);
            BigDecimal deduct = wi.getDeductRate() == null ? BigDecimal.ZERO : wi.getDeductRate();
            if (deduct.signum() < 0 || deduct.compareTo(new BigDecimal("0.3")) > 0) {
                throw new BizException(3016, "扣杂率需在 0-30% 之间");
            }
            BigDecimal amount = item.getPrice().multiply(net)
                    .multiply(BigDecimal.ONE.subtract(deduct))
                    .setScale(2, RoundingMode.HALF_UP);
            item.setWeight(gross);
            item.setTareWeight(tare);
            item.setNetWeight(net);
            item.setDeductRate(deduct);
            item.setAmount(amount);
            item.setStatus("DONE");
            orderItemMapper.updateById(item);
            changed.add(item);
            totalWeight = totalWeight.add(net);
            totalAmount = totalAmount.add(amount);

            Weighing w = new Weighing();
            w.setOrderId(order.getId());
            w.setItemId(item.getId());
            w.setOrderNo(order.getOrderNo());
            w.setCategoryName(item.getCategoryName());
            w.setGrossWeight(gross);
            w.setTareWeight(tare);
            w.setNetWeight(net);
            w.setDeductRate(deduct);
            w.setUnitPrice(item.getPrice());
            w.setAmount(amount);
            w.setSource(StringUtils.hasText(req.getSource()) ? req.getSource() : "MANUAL");
            w.setPhotos(wi.getPhotos());
            w.setSignature(StringUtils.hasText(req.getSignature()) ? req.getSignature() : "电子签名");
            w.setOperator(StringUtils.hasText(req.getOperator()) ? req.getOperator()
                    : AuthContext.get().getDisplayName());
            w.setCreatedAt(LocalDateTime.now());
            weighingMapper.insert(w);
        }
        order.setTotalWeight(totalWeight);
        order.setTotalAmount(totalAmount);
        order.setStatus("COMPLETED");
        order.setCompletedAt(LocalDateTime.now());
        orderMapper.updateById(order);

        if (order.getMemberId() != null) {
            creditMember(order, totalAmount);
        }
        if (order.getCollectorId() != null) {
            jdbcTemplate.update("update t_collector set total_orders = total_orders + 1, total_weight = total_weight + ? where id = ? and tenant_id = ?",
                    totalWeight, order.getCollectorId(), tenantId);
        }
        for (OrderItem item : changed) {
            inbound(tenantId, order, item);
        }
        return detail(id);
    }

    public List<Map<String, Object>> pool() {
        List<Order> orders = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getStatus, "PENDING_ASSIGN").orderByAsc(Order::getCreatedAt).last("limit 100"));
        Map<Long, String> stations = nameMap(stationMapper.selectList(null), Station::getId, Station::getName);
        return orders.stream().map(o -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", o.getId());
            m.put("orderNo", o.getOrderNo());
            m.put("contact", o.getContact());
            m.put("phone", o.getPhone());
            m.put("address", o.getAddress());
            m.put("stationName", stations.getOrDefault(o.getStationId(), "-"));
            m.put("estWeight", o.getEstWeight());
            m.put("itemCount", o.getItemCount());
            m.put("appointmentStart", o.getAppointmentStart());
            m.put("createdAt", o.getCreatedAt());
            m.put("waitedMinutes", o.getCreatedAt() == null ? 0 :
                    java.time.Duration.between(o.getCreatedAt(), LocalDateTime.now()).toMinutes());
            return m;
        }).toList();
    }

    private void inbound(Long tenantId, Order order, OrderItem item) {
        Inbound inbound = new Inbound();
        inbound.setInboundNo(codeGenerator.daily("RK", tenantId));
        inbound.setStationId(order.getStationId());
        inbound.setCategoryId(item.getCategoryId());
        inbound.setCategoryName(item.getCategoryName());
        inbound.setSourceType("ORDER");
        inbound.setSourceNo(order.getOrderNo());
        inbound.setWeight(item.getNetWeight());
        inbound.setUnitPrice(item.getPrice());
        inbound.setAmount(item.getAmount());
        inbound.setStatus("NORMAL");
        inbound.setCreatedAt(LocalDateTime.now());
        inboundMapper.insert(inbound);

        Stock stock = stockMapper.selectOne(new LambdaQueryWrapper<Stock>()
                .eq(Stock::getStationId, order.getStationId()).eq(Stock::getCategoryId, item.getCategoryId()));
        if (stock == null) {
            stock = new Stock();
            stock.setStationId(order.getStationId());
            stock.setCategoryId(item.getCategoryId());
            stock.setCategoryName(item.getCategoryName());
            stock.setInWeight(item.getNetWeight());
            stock.setPackedWeight(BigDecimal.ZERO);
            stock.setOutWeight(BigDecimal.ZERO);
            stock.setAvailableWeight(item.getNetWeight());
            stock.setInAmount(item.getAmount());
            stock.setAvgCost(item.getNetWeight().signum() == 0 ? BigDecimal.ZERO
                    : item.getAmount().divide(item.getNetWeight(), 4, RoundingMode.HALF_UP));
            stockMapper.insert(stock);
        } else {
            BigDecimal newIn = stock.getInWeight().add(item.getNetWeight());
            BigDecimal newAmount = stock.getInAmount().add(item.getAmount());
            stock.setInWeight(newIn);
            stock.setInAmount(newAmount);
            stock.setAvailableWeight(stock.getAvailableWeight().add(item.getNetWeight()));
            stock.setAvgCost(newIn.signum() == 0 ? BigDecimal.ZERO : newAmount.divide(newIn, 4, RoundingMode.HALF_UP));
            stockMapper.updateById(stock);
        }
    }

    private void creditMember(Order order, BigDecimal amount) {
        Wallet wallet = walletMapper.selectOne(new LambdaQueryWrapper<Wallet>()
                .eq(Wallet::getOwnerType, "MEMBER").eq(Wallet::getOwnerId, order.getMemberId()));
        if (wallet == null) {
            wallet = new Wallet();
            wallet.setOwnerType("MEMBER");
            wallet.setOwnerId(order.getMemberId());
            wallet.setOwnerName(order.getContact());
            wallet.setBalance(BigDecimal.ZERO);
            wallet.setFrozen(BigDecimal.ZERO);
            wallet.setTotalIncome(BigDecimal.ZERO);
            wallet.setVersion(0);
            wallet.setCreatedAt(LocalDateTime.now());
            walletMapper.insert(wallet);
        }
        BigDecimal newBalance = wallet.getBalance().add(amount);
        wallet.setBalance(newBalance);
        wallet.setTotalIncome(wallet.getTotalIncome().add(amount));
        walletMapper.updateById(wallet);

        WalletTxn txn = new WalletTxn();
        txn.setWalletId(wallet.getId());
        txn.setTxnNo(codeGenerator.timestamp("W"));
        txn.setType("INCOME");
        txn.setAmount(amount);
        txn.setBalanceAfter(newBalance);
        txn.setRefType("ORDER");
        txn.setRefId(order.getId());
        txn.setRemark("订单 " + order.getOrderNo() + " 回收结算");
        txn.setCreatedAt(LocalDateTime.now());
        walletTxnMapper.insert(txn);

        jdbcTemplate.update("update t_member set total_weight = total_weight + ?, total_amount = total_amount + ?, points = points + ? where id = ? and tenant_id = ?",
                order.getTotalWeight(), amount, amount.intValue(), order.getMemberId(), order.getTenantId());
    }

    private BigDecimal resolvePrice(Long tenantId, Long stationId, Long categoryId) {
        Price price = priceMapper.selectOne(new LambdaQueryWrapper<Price>()
                .eq(Price::getStationId, stationId).eq(Price::getCategoryId, categoryId));
        if (price == null) {
            price = priceMapper.selectOne(new LambdaQueryWrapper<Price>()
                    .eq(Price::getStationId, 0L).eq(Price::getCategoryId, categoryId));
        }
        return price == null ? null : price.getPrice();
    }

    private void checkTenantWritable(Long tenantId) {
        String status = jdbcTemplate.queryForObject("select status from platform_tenant where id = ?", String.class, tenantId);
        if ("ARREARS".equals(status)) {
            throw new BizException(3017, "企业已欠费，当前仅可查看与导出，不可新增订单");
        }
        if ("SUSPENDED".equals(status) || "EXPIRED".equals(status)) {
            throw new BizException(3018, "企业服务已停用");
        }
    }

    private void require(String current, String expect) {
        if (!expect.equals(current)) {
            throw new BizException(3019, "订单状态不允许该操作（当前：" + statusText(current) + "）");
        }
    }

    private String statusText(String status) {
        return switch (status) {
            case "PENDING_ASSIGN" -> "待接单";
            case "ACCEPTED" -> "已接单";
            case "DEPARTED" -> "已出发";
            case "ARRIVED" -> "已到达";
            case "WEIGHING" -> "称重中";
            case "PENDING_CONFIRM" -> "待确认";
            case "COMPLETED" -> "已完成";
            case "CANCELLED" -> "已取消";
            default -> status;
        };
    }

    private String prefix(String type) {
        if ("STATION".equals(type)) {
            return "ZD";
        }
        if ("ENTERPRISE".equals(type)) {
            return "QY";
        }
        return "HM";
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{}";
        }
    }

    private <T> Map<Long, String> nameMap(List<T> list, java.util.function.Function<T, Long> idFn,
                                          java.util.function.Function<T, String> nameFn) {
        Map<Long, String> map = new HashMap<>();
        list.forEach(item -> map.put(idFn.apply(item), nameFn.apply(item)));
        return map;
    }
}
