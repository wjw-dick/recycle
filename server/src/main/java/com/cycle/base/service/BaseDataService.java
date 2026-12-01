package com.cycle.base.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cycle.base.dto.BaseDtos;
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
import com.cycle.common.BizException;
import com.cycle.common.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class BaseDataService {
    private final CategoryMapper categoryMapper;
    private final PriceMapper priceMapper;
    private final StationMapper stationMapper;
    private final MemberMapper memberMapper;
    private final CollectorMapper collectorMapper;
    private final JdbcTemplate jdbcTemplate;

    public List<Map<String, Object>> categoryTree() {
        List<Category> all = categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .orderByAsc(Category::getSort).orderByAsc(Category::getId));
        Map<Long, BigDecimal> prices = new HashMap<>();
        priceMapper.selectList(new LambdaQueryWrapper<Price>().eq(Price::getStationId, 0L))
                .forEach(p -> prices.put(p.getCategoryId(), p.getPrice()));
        List<Map<String, Object>> roots = new ArrayList<>();
        Map<Long, Map<String, Object>> nodes = new LinkedHashMap<>();
        for (Category c : all) {
            Map<String, Object> node = toCategoryNode(c, prices.get(c.getId()));
            node.put("children", new ArrayList<Map<String, Object>>());
            nodes.put(c.getId(), node);
            if (c.getParentId() == null || c.getParentId() == 0) {
                roots.add(node);
            }
        }
        for (Category c : all) {
            if (c.getParentId() != null && c.getParentId() != 0) {
                Map<String, Object> parent = nodes.get(c.getParentId());
                if (parent != null) {
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> children = (List<Map<String, Object>>) parent.get("children");
                    children.add(nodes.get(c.getId()));
                }
            }
        }
        return roots;
    }

    public List<Category> categoryList() {
        return categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .orderByAsc(Category::getSort).orderByAsc(Category::getId));
    }

    public Long saveCategory(Category req) {
        if (!StringUtils.hasText(req.getName())) {
            throw new BizException("品类名称不能为空");
        }
        if (req.getParentId() == null) {
            req.setParentId(0L);
        }
        if (req.getParentId() > 0) {
            Category parent = categoryMapper.selectById(req.getParentId());
            if (parent == null) {
                throw new BizException("上级品类不存在");
            }
            req.setLevel(parent.getLevel() + 1);
        } else {
            req.setLevel(1);
        }
        if (req.getUnit() == null) {
            req.setUnit("kg");
        }
        if (req.getStatus() == null) {
            req.setStatus(1);
        }
        if (req.getSort() == null) {
            req.setSort(0);
        }
        if (req.getHazmat() == null) {
            req.setHazmat(0);
        }
        if (req.getId() == null) {
            categoryMapper.insert(req);
        } else {
            Category old = categoryMapper.selectById(req.getId());
            if (old != null && old.getHazmat() != null && old.getHazmat() == 1) {
                req.setHazmat(1);
                req.setStatus(0);
            }
            categoryMapper.updateById(req);
        }
        return req.getId();
    }

    public void deleteCategory(Long id) {
        Category c = categoryMapper.selectById(id);
        if (c == null) {
            return;
        }
        if (c.getHazmat() != null && c.getHazmat() == 1) {
            throw new BizException("危废品类为系统内置，不可删除");
        }
        Long children = categoryMapper.selectCount(new LambdaQueryWrapper<Category>().eq(Category::getParentId, id));
        if (children != null && children > 0) {
            throw new BizException("请先删除下级品类");
        }
        Long used = jdbcTemplate.queryForObject("select count(*) from t_order_item where tenant_id = ? and category_id = ?",
                Long.class, com.cycle.common.AuthContext.tenantId(), id);
        if (used != null && used > 0) {
            throw new BizException("该品类已被订单使用，只能停用不可删除");
        }
        categoryMapper.deleteById(id);
        jdbcTemplate.update("delete from t_price where tenant_id = ? and category_id = ?",
                com.cycle.common.AuthContext.tenantId(), id);
    }

    public List<Station> stations() {
        return stationMapper.selectList(new LambdaQueryWrapper<Station>().orderByAsc(Station::getId));
    }

    public Long saveStation(BaseDtos.StationReq req, Long id) {
        Station s = new Station();
        s.setId(id);
        s.setName(req.getName());
        s.setAddress(req.getAddress());
        s.setLng(req.getLng());
        s.setLat(req.getLat());
        s.setServiceRadius(req.getServiceRadius());
        s.setBusinessHours(req.getBusinessHours());
        s.setManager(req.getManager());
        s.setPhone(req.getPhone());
        s.setStatus(req.getStatus());
        if (id == null) {
            stationMapper.insert(s);
        } else {
            stationMapper.updateById(s);
        }
        return s.getId();
    }

    public PageResult<Map<String, Object>> memberPage(long page, long size, String keyword) {
        LambdaQueryWrapper<Member> q = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            q.and(w -> w.like(Member::getNickname, keyword).or().like(Member::getPhone, keyword));
        }
        q.orderByDesc(Member::getCreatedAt);
        Page<Member> p = memberMapper.selectPage(Page.of(page, size), q);
        Map<Long, String> stations = stationNames();
        List<Map<String, Object>> records = p.getRecords().stream().map(m -> {
            Map<String, Object> row = new HashMap<>();
            row.put("id", m.getId());
            row.put("nickname", m.getNickname());
            row.put("phone", maskPhone(m.getPhone()));
            row.put("avatar", m.getAvatar());
            row.put("source", m.getSource());
            row.put("stationId", m.getStationId());
            row.put("stationName", stations.getOrDefault(m.getStationId(), "-"));
            row.put("level", m.getLevel());
            row.put("totalWeight", m.getTotalWeight());
            row.put("totalAmount", m.getTotalAmount());
            row.put("points", m.getPoints());
            row.put("status", m.getStatus());
            row.put("createdAt", m.getCreatedAt());
            return row;
        }).toList();
        return PageResult.of(records, p.getTotal(), page, size);
    }

    public Long saveMember(BaseDtos.MemberReq req) {
        Long exist = jdbcTemplate.queryForObject("select count(*) from t_member where tenant_id = ? and phone = ?",
                Long.class, com.cycle.common.AuthContext.tenantId(), req.getPhone());
        if (exist != null && exist > 0) {
            throw new BizException("该手机号已存在");
        }
        Member m = new Member();
        m.setNickname(req.getNickname());
        m.setPhone(req.getPhone());
        m.setSource(req.getSource());
        m.setStationId(req.getStationId());
        m.setLevel("普通");
        m.setTotalWeight(BigDecimal.ZERO);
        m.setTotalAmount(BigDecimal.ZERO);
        m.setPoints(0);
        m.setStatus("NORMAL");
        memberMapper.insert(m);
        return m.getId();
    }

    public void updateMemberStatus(Long id, String status) {
        Member m = memberMapper.selectById(id);
        if (m == null) {
            throw new BizException("会员不存在");
        }
        m.setStatus(status);
        memberMapper.updateById(m);
    }

    public List<Map<String, Object>> collectors() {
        List<Collector> list = collectorMapper.selectList(new LambdaQueryWrapper<Collector>().orderByAsc(Collector::getId));
        Map<Long, String> stations = stationNames();
        return list.stream().map(c -> {
            Map<String, Object> row = new HashMap<>();
            row.put("id", c.getId());
            row.put("name", c.getName());
            row.put("phone", maskPhone(c.getPhone()));
            row.put("stationId", c.getStationId());
            row.put("stationName", stations.getOrDefault(c.getStationId(), "-"));
            row.put("vehicle", c.getVehicle());
            row.put("categories", c.getCategories());
            row.put("status", c.getStatus());
            row.put("creditScore", c.getCreditScore());
            row.put("totalOrders", c.getTotalOrders());
            row.put("totalWeight", c.getTotalWeight());
            row.put("createdAt", c.getCreatedAt());
            return row;
        }).toList();
    }

    public Long saveCollector(BaseDtos.CollectorReq req, Long id) {
        Collector c = new Collector();
        c.setId(id);
        c.setName(req.getName());
        c.setPhone(req.getPhone());
        c.setStationId(req.getStationId());
        c.setVehicle(req.getVehicle());
        c.setCategories(req.getCategories());
        c.setStatus(req.getStatus());
        if (id == null) {
            c.setCreditScore(100);
            c.setTotalOrders(0);
            c.setTotalWeight(BigDecimal.ZERO);
            collectorMapper.insert(c);
            // 同步创建一线账号，默认密码 Collector@123
            String username = "c" + c.getId();
            Long count = jdbcTemplate.queryForObject("select count(*) from t_sys_user where tenant_id = ? and username = ?",
                    Long.class, c.getTenantId(), username);
            if (count == null || count == 0) {
                jdbcTemplate.update("insert into t_sys_user(tenant_id, username, password, nickname, role_code, station_id, status, created_at) values(?,?,?,?,?,?,1,now())",
                        c.getTenantId(), username, new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder().encode("Collector@123"),
                        c.getName(), "COLLECTOR", c.getStationId());
            }
        } else {
            collectorMapper.updateById(c);
        }
        return c.getId();
    }

    public void updateCollectorStatus(Long id, Integer status) {
        Collector c = collectorMapper.selectById(id);
        if (c == null) {
            throw new BizException("回收员不存在");
        }
        c.setStatus(status);
        collectorMapper.updateById(c);
    }

    public List<Map<String, Object>> prices(Long stationId) {
        List<Category> leaves = categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .ne(Category::getParentId, 0L).eq(Category::getStatus, 1).orderByAsc(Category::getSort));
        Map<Long, Price> base = new HashMap<>();
        priceMapper.selectList(new LambdaQueryWrapper<Price>().eq(Price::getStationId, 0L))
                .forEach(p -> base.put(p.getCategoryId(), p));
        Map<Long, Price> station = new HashMap<>();
        if (stationId != null && stationId > 0) {
            priceMapper.selectList(new LambdaQueryWrapper<Price>().eq(Price::getStationId, stationId))
                    .forEach(p -> station.put(p.getCategoryId(), p));
        }
        Map<Long, String> parents = new HashMap<>();
        categoryMapper.selectList(null).forEach(c -> parents.put(c.getId(), c.getName()));
        Map<Long, Long> parentIds = new HashMap<>();
        categoryMapper.selectList(null).forEach(c -> parentIds.put(c.getId(), c.getParentId()));
        return leaves.stream().map(c -> {
            Map<String, Object> row = new LinkedHashMap<>();
            Price b = base.get(c.getId());
            Price s = station.get(c.getId());
            row.put("categoryId", c.getId());
            row.put("categoryName", c.getName());
            row.put("parentName", parents.getOrDefault(parentIds.get(c.getId()), ""));
            row.put("unit", c.getUnit());
            row.put("basePrice", b == null ? BigDecimal.ZERO : b.getPrice());
            row.put("stationPrice", s == null ? null : s.getPrice());
            row.put("effectivePrice", s != null ? s.getPrice() : (b == null ? BigDecimal.ZERO : b.getPrice()));
            row.put("version", s != null ? s.getVersion() : (b == null ? 0 : b.getVersion()));
            return row;
        }).toList();
    }

    @Transactional
    public int savePrices(BaseDtos.PriceBatchReq req) {
        Long tenantId = com.cycle.common.AuthContext.tenantId();
        Long stationId = req.getStationId() == null ? 0L : req.getStationId();
        Integer maxVersion = jdbcTemplate.queryForObject(
                "select coalesce(max(version),0) from t_price where tenant_id = ? and station_id = ?",
                Integer.class, tenantId, stationId);
        int version = (maxVersion == null ? 0 : maxVersion) + 1;
        int count = 0;
        for (BaseDtos.PriceItem item : req.getItems()) {
            if (item.getPrice() == null || item.getPrice().signum() < 0) {
                throw new BizException("价格不能为负数");
            }
            Price exist = priceMapper.selectOne(new LambdaQueryWrapper<Price>()
                    .eq(Price::getStationId, stationId).eq(Price::getCategoryId, item.getCategoryId()));
            if (exist == null) {
                Price p = new Price();
                p.setCategoryId(item.getCategoryId());
                p.setStationId(stationId);
                p.setPrice(item.getPrice());
                p.setVersion(version);
                p.setStatus(1);
                p.setEffectiveAt(LocalDateTime.now());
                priceMapper.insert(p);
            } else {
                exist.setPrice(item.getPrice());
                exist.setVersion(version);
                exist.setEffectiveAt(LocalDateTime.now());
                priceMapper.updateById(exist);
            }
            count++;
        }
        return count;
    }

    public List<Map<String, Object>> priceVersions() {
        return jdbcTemplate.queryForList(
                "select version, max(effective_at) effective_at, count(*) item_count, max(station_id) station_id " +
                        "from t_price where tenant_id = ? group by version order by version desc limit 20",
                com.cycle.common.AuthContext.tenantId());
    }

    public Map<String, Object> options() {
        Map<String, Object> m = new HashMap<>();
        m.put("stations", stations());
        m.put("categories", categoryList().stream().filter(c -> c.getParentId() != 0 && c.getStatus() == 1)
                .map(c -> Map.of("id", c.getId(), "name", c.getName(), "unit", c.getUnit())).toList());
        m.put("collectors", collectorMapper.selectList(new LambdaQueryWrapper<Collector>().eq(Collector::getStatus, 1))
                .stream().map(c -> Map.of("id", c.getId(), "name", c.getName(), "stationId", c.getStationId() == null ? 0 : c.getStationId())).toList());
        m.put("members", memberMapper.selectList(new LambdaQueryWrapper<Member>().eq(Member::getStatus, "NORMAL").last("limit 200"))
                .stream().map(c -> Map.of("id", c.getId(), "name", c.getNickname() == null ? c.getPhone() : c.getNickname())).toList());
        m.put("customers", jdbcTemplate.queryForList(
                "select id, name, type from t_customer where tenant_id = ? order by id desc",
                com.cycle.common.AuthContext.tenantId()));
        return m;
    }

    private Map<Long, String> stationNames() {
        Map<Long, String> map = new HashMap<>();
        stationMapper.selectList(null).forEach(s -> map.put(s.getId(), s.getName()));
        return map;
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    private Map<String, Object> toCategoryNode(Category c, BigDecimal basePrice) {
        Map<String, Object> node = new HashMap<>();
        node.put("id", c.getId());
        node.put("parentId", c.getParentId());
        node.put("name", c.getName());
        node.put("level", c.getLevel());
        node.put("unit", c.getUnit());
        node.put("hazmat", c.getHazmat());
        node.put("sort", c.getSort());
        node.put("status", c.getStatus());
        node.put("basePrice", basePrice);
        return node;
    }
}
