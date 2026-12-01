package com.cycle.trade.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cycle.common.AuthContext;
import com.cycle.common.BizException;
import com.cycle.common.CodeGenerator;
import com.cycle.common.PageResult;
import com.cycle.trade.dto.TradeDtos;
import com.cycle.trade.entity.Wallet;
import com.cycle.trade.entity.WalletTxn;
import com.cycle.trade.entity.Withdraw;
import com.cycle.trade.mapper.WalletMapper;
import com.cycle.trade.mapper.WalletTxnMapper;
import com.cycle.trade.mapper.WithdrawMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SettlementService {
    private final WalletMapper walletMapper;
    private final WalletTxnMapper walletTxnMapper;
    private final WithdrawMapper withdrawMapper;
    private final CodeGenerator codeGenerator;

    public PageResult<Map<String, Object>> wallets(long page, long size, String ownerType, String keyword) {
        LambdaQueryWrapper<Wallet> q = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(ownerType)) {
            q.eq(Wallet::getOwnerType, ownerType);
        }
        if (StringUtils.hasText(keyword)) {
            q.like(Wallet::getOwnerName, keyword);
        }
        q.orderByDesc(Wallet::getBalance);
        Page<Wallet> p = walletMapper.selectPage(Page.of(page, size), q);
        List<Map<String, Object>> records = p.getRecords().stream().map(w -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", w.getId());
            m.put("ownerType", w.getOwnerType());
            m.put("ownerId", w.getOwnerId());
            m.put("ownerName", w.getOwnerName());
            m.put("balance", w.getBalance());
            m.put("frozen", w.getFrozen());
            m.put("totalIncome", w.getTotalIncome());
            m.put("createdAt", w.getCreatedAt());
            return m;
        }).toList();
        return PageResult.of(records, p.getTotal(), page, size);
    }

    public PageResult<WalletTxn> transactions(Long walletId, long page, long size) {
        Page<WalletTxn> p = walletTxnMapper.selectPage(Page.of(page, size),
                new LambdaQueryWrapper<WalletTxn>().eq(WalletTxn::getWalletId, walletId)
                        .orderByDesc(WalletTxn::getCreatedAt));
        return PageResult.of(p.getRecords(), p.getTotal(), page, size);
    }

    @Transactional
    public void adjust(Long walletId, BigDecimal amount, String remark) {
        Wallet wallet = walletMapper.selectById(walletId);
        if (wallet == null) {
            throw new BizException(4001, "钱包不存在");
        }
        BigDecimal newBalance = wallet.getBalance().add(amount);
        if (newBalance.signum() < 0) {
            throw new BizException(4002, "调账后余额不能为负");
        }
        wallet.setBalance(newBalance);
        walletMapper.updateById(wallet);
        WalletTxn txn = new WalletTxn();
        txn.setWalletId(walletId);
        txn.setTxnNo(codeGenerator.timestamp("W"));
        txn.setType("ADJUST");
        txn.setAmount(amount);
        txn.setBalanceAfter(newBalance);
        txn.setRefType("MANUAL");
        txn.setRemark(StringUtils.hasText(remark) ? remark : "管理员调账");
        txn.setCreatedAt(LocalDateTime.now());
        walletTxnMapper.insert(txn);
    }

    @Transactional
    public void applyWithdraw(TradeDtos.WithdrawApplyReq req) {
        Wallet wallet = walletMapper.selectOne(new LambdaQueryWrapper<Wallet>()
                .eq(Wallet::getOwnerType, req.getOwnerType()).eq(Wallet::getOwnerId, req.getOwnerId()));
        if (wallet == null) {
            throw new BizException(4001, "钱包不存在");
        }
        if (req.getAmount().signum() <= 0 || wallet.getBalance().compareTo(req.getAmount()) < 0) {
            throw new BizException(4003, "可提现余额不足");
        }
        wallet.setBalance(wallet.getBalance().subtract(req.getAmount()));
        wallet.setFrozen(wallet.getFrozen().add(req.getAmount()));
        walletMapper.updateById(wallet);

        Withdraw w = new Withdraw();
        w.setWithdrawNo(codeGenerator.daily("TX", AuthContext.tenantId()));
        w.setOwnerType(req.getOwnerType());
        w.setOwnerId(req.getOwnerId());
        w.setOwnerName(wallet.getOwnerName());
        w.setAmount(req.getAmount());
        w.setStatus("PENDING");
        w.setAccountInfo(req.getAccountInfo());
        w.setCreatedAt(LocalDateTime.now());
        withdrawMapper.insert(w);

        txn(wallet, "FROZEN", req.getAmount().negate(), wallet.getBalance(), "WITHDRAW", w.getId(), "提现冻结");
    }

    public PageResult<Map<String, Object>> withdrawals(long page, long size, String status) {
        LambdaQueryWrapper<Withdraw> q = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) {
            q.eq(Withdraw::getStatus, status);
        }
        q.orderByDesc(Withdraw::getCreatedAt);
        Page<Withdraw> p = withdrawMapper.selectPage(Page.of(page, size), q);
        List<Map<String, Object>> records = p.getRecords().stream().map(w -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", w.getId());
            m.put("withdrawNo", w.getWithdrawNo());
            m.put("ownerType", w.getOwnerType());
            m.put("ownerName", w.getOwnerName());
            m.put("amount", w.getAmount());
            m.put("status", w.getStatus());
            m.put("accountInfo", w.getAccountInfo());
            m.put("rejectReason", w.getRejectReason());
            m.put("createdAt", w.getCreatedAt());
            m.put("reviewedAt", w.getReviewedAt());
            return m;
        }).toList();
        return PageResult.of(records, p.getTotal(), page, size);
    }

    @Transactional
    public void approveWithdraw(Long id) {
        Withdraw w = withdrawMapper.selectById(id);
        if (w == null || !"PENDING".equals(w.getStatus())) {
            throw new BizException(4004, "提现单不存在或已处理");
        }
        Wallet wallet = findWallet(w.getOwnerType(), w.getOwnerId());
        if (wallet == null || wallet.getFrozen().compareTo(w.getAmount()) < 0) {
            throw new BizException(4005, "冻结金额异常，无法打款");
        }
        wallet.setFrozen(wallet.getFrozen().subtract(w.getAmount()));
        walletMapper.updateById(wallet);
        w.setStatus("APPROVED");
        w.setReviewedAt(LocalDateTime.now());
        withdrawMapper.updateById(w);
        txn(wallet, "WITHDRAW", w.getAmount().negate(), wallet.getBalance(), "WITHDRAW", w.getId(), "提现打款");
    }

    @Transactional
    public void rejectWithdraw(Long id, String reason) {
        Withdraw w = withdrawMapper.selectById(id);
        if (w == null || !"PENDING".equals(w.getStatus())) {
            throw new BizException(4004, "提现单不存在或已处理");
        }
        Wallet wallet = findWallet(w.getOwnerType(), w.getOwnerId());
        if (wallet == null) {
            throw new BizException(4001, "钱包不存在");
        }
        wallet.setFrozen(wallet.getFrozen().subtract(w.getAmount()));
        wallet.setBalance(wallet.getBalance().add(w.getAmount()));
        walletMapper.updateById(wallet);
        w.setStatus("REJECTED");
        w.setRejectReason(reason);
        w.setReviewedAt(LocalDateTime.now());
        withdrawMapper.updateById(w);
        txn(wallet, "UNFROZEN", w.getAmount(), wallet.getBalance(), "WITHDRAW", w.getId(), "提现驳回退回");
    }

    private Wallet findWallet(String ownerType, Long ownerId) {
        return walletMapper.selectOne(new LambdaQueryWrapper<Wallet>()
                .eq(Wallet::getOwnerType, ownerType).eq(Wallet::getOwnerId, ownerId));
    }

    private void txn(Wallet wallet, String type, BigDecimal amount, BigDecimal balanceAfter,
                     String refType, Long refId, String remark) {
        WalletTxn txn = new WalletTxn();
        txn.setWalletId(wallet.getId());
        txn.setTxnNo(codeGenerator.timestamp("W"));
        txn.setType(type);
        txn.setAmount(amount);
        txn.setBalanceAfter(balanceAfter);
        txn.setRefType(refType);
        txn.setRefId(refId);
        txn.setRemark(remark);
        txn.setCreatedAt(LocalDateTime.now());
        walletTxnMapper.insert(txn);
    }
}
