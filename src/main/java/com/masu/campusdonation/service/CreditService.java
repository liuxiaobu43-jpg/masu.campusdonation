package com.masu.campusdonation.service;

import com.masu.campusdonation.entity.CreditHistory;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.CreditHistoryRepository;
import com.masu.campusdonation.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 信用分管理服务
 * 负责用户信用分的增减、等级更新、冻结判断等
 */
@Service
public class CreditService {

    private static final Logger log = LoggerFactory.getLogger(CreditService.class);

    // 信用分规则常量
    private static final int DONATION_COMPLETE_SCORE = 8;     // 完成捐赠加分
    private static final int CLAIM_COMPLETE_SCORE = 4;        // 完成认领加分
    private static final int GOOD_REVIEW_SCORE = 3;           // 获得好评加分
    private static final int QUICK_RESPONSE_SCORE = 1;        // 快速响应加分
    private static final int HIGH_QUALITY_DONATION_SCORE = 2; // 高质量捐赠加分

    private static final int MIN_CREDIT_FREEZE = 40;          // 冻结线（优化后）
    private static final int MIN_CREDIT_WARNING = 70;         // 观察线（优化后）

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CreditHistoryRepository creditHistoryRepository;

    /**
     * 捐赠完成加分
     * 根据需求：成功捐赠后，发布者信用分+8分
     */
    @Transactional(noRollbackFor = {RuntimeException.class, IllegalArgumentException.class})
    public void addCreditForDonation(Long userId, Long itemId, String itemTitle) {
        log.info("为用户 {} 添加捐赠完成信用分", userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        int oldScore = user.getCreditScore();
        int newScore = oldScore + DONATION_COMPLETE_SCORE;

        user.setCreditScore(newScore);
        updateUserLevel(user);
        userRepository.save(user);

        // 记录信用分变动
        CreditHistory history = new CreditHistory();
        history.setUser(user);
        history.setChangeAmount(DONATION_COMPLETE_SCORE);
        history.setBalanceAfter(newScore);
        history.setDescription(String.format("完成捐赠物品「%s」", itemTitle));
        history.setChangeType(CreditHistory.ChangeType.DONATION);
        history.setRelatedItemId(itemId);
        creditHistoryRepository.save(history);

        log.info("用户 {} 捐赠完成，信用分从 {} 增加到 {}", userId, oldScore, newScore);
    }

    /**
     * 认领完成加分
     * 根据需求：成功完成认领，认领者信用分+4分
     */
    @Transactional(noRollbackFor = {RuntimeException.class, IllegalArgumentException.class})
    public void addCreditForClaim(Long userId, Long claimId, String itemTitle) {
        log.info("为用户 {} 添加认领完成信用分", userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        int oldScore = user.getCreditScore();
        int newScore = oldScore + CLAIM_COMPLETE_SCORE;

        user.setCreditScore(newScore);
        updateUserLevel(user);
        userRepository.save(user);

        // 记录信用分变动
        CreditHistory history = new CreditHistory();
        history.setUser(user);
        history.setChangeAmount(CLAIM_COMPLETE_SCORE);
        history.setBalanceAfter(newScore);
        history.setDescription(String.format("完成认领物品「%s」", itemTitle));
        history.setChangeType(CreditHistory.ChangeType.CLAIM);
        history.setRelatedClaimId(claimId);
        creditHistoryRepository.save(history);

        log.info("用户 {} 认领完成，信用分从 {} 增加到 {}", userId, oldScore, newScore);
    }

    /**
     * 获得好评加分
     * 根据需求：获得认领者好评，额外+3分
     */
    @Transactional(noRollbackFor = {RuntimeException.class, IllegalArgumentException.class})
    public void addCreditForGoodReview(Long userId, Long itemId, String reviewerName) {
        log.info("为用户 {} 添加好评信用分", userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        int oldScore = user.getCreditScore();
        int newScore = oldScore + GOOD_REVIEW_SCORE;

        user.setCreditScore(newScore);
        updateUserLevel(user);
        userRepository.save(user);

        // 记录信用分变动
        CreditHistory history = new CreditHistory();
        history.setUser(user);
        history.setChangeAmount(GOOD_REVIEW_SCORE);
        history.setBalanceAfter(newScore);
        history.setDescription(String.format("收到来自「%s」的好评", reviewerName));
        history.setChangeType(CreditHistory.ChangeType.REVIEW);
        history.setRelatedItemId(itemId);
        creditHistoryRepository.save(history);

        log.info("用户 {} 获得好评，信用分从 {} 增加到 {}", userId, oldScore, newScore);
    }

    /**
     * 快速响应加分
     * 根据需求：24小时内响应认领申请，额外+1分
     */
    @Transactional(noRollbackFor = {RuntimeException.class, IllegalArgumentException.class})
    public void addCreditForQuickResponse(Long userId) {
        log.info("为用户 {} 添加快速响应信用分", userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        int oldScore = user.getCreditScore();
        int newScore = oldScore + QUICK_RESPONSE_SCORE;

        user.setCreditScore(newScore);

        // 更新快速响应次数统计
        user.setFastResponseCount(user.getFastResponseCount() + 1);

        updateUserLevel(user);
        userRepository.save(user);

        // 记录信用分变动
        CreditHistory history = new CreditHistory();
        history.setUser(user);
        history.setChangeAmount(QUICK_RESPONSE_SCORE);
        history.setBalanceAfter(newScore);
        history.setDescription("24小时内快速响应申请");
        history.setChangeType(CreditHistory.ChangeType.FAST_RESPONSE);
        creditHistoryRepository.save(history);

        log.info("用户 {} 快速响应，信用分从 {} 增加到 {}，快速响应次数: {}",
                 userId, oldScore, newScore, user.getFastResponseCount());
    }

    /**
     * 高质量捐赠加分
     * 根据需求：高质量捐赠（描述详细、图片清晰），额外+2分
     */
    @Transactional(noRollbackFor = {RuntimeException.class, IllegalArgumentException.class})
    public void addCreditForHighQualityDonation(Long userId, Long itemId) {
        log.info("为用户 {} 添加高质量捐赠信用分", userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        int oldScore = user.getCreditScore();
        int newScore = oldScore + HIGH_QUALITY_DONATION_SCORE;

        user.setCreditScore(newScore);
        updateUserLevel(user);
        userRepository.save(user);

        // 记录信用分变动
        CreditHistory history = new CreditHistory();
        history.setUser(user);
        history.setChangeAmount(HIGH_QUALITY_DONATION_SCORE);
        history.setBalanceAfter(newScore);
        history.setDescription("发布高质量捐赠物品");
        history.setChangeType(CreditHistory.ChangeType.REWARD);
        history.setRelatedItemId(itemId);
        creditHistoryRepository.save(history);

        log.info("用户 {} 高质量捐赠，信用分从 {} 增加到 {}", userId, oldScore, newScore);
    }

    /**
     * 违规扣分
     */
    @Transactional(noRollbackFor = {RuntimeException.class, IllegalArgumentException.class})
    public void deductCredit(Long userId, int amount, String reason, CreditHistory.ChangeType changeType) {
        log.info("为用户 {} 扣除信用分 {}, 原因: {}", userId, amount, reason);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        int oldScore = user.getCreditScore();
        int newScore = Math.max(0, oldScore - amount); // 确保不低于0

        user.setCreditScore(newScore);
        updateUserLevel(user);

        // 检查是否需要冻结
        checkAndFreeze(user);

        userRepository.save(user);

        // 记录信用分变动
        CreditHistory history = new CreditHistory();
        history.setUser(user);
        history.setChangeAmount(-amount);
        history.setBalanceAfter(newScore);
        history.setDescription(reason);
        history.setChangeType(changeType);
        creditHistoryRepository.save(history);

        log.warn("用户 {} 被扣除信用分，从 {} 降至 {}, 原因: {}", userId, oldScore, newScore, reason);
    }

    /**
     * 暂时保留，待后端管理员功能完善后整合
     */
    public void deductCreditForReport(Long userId, int amount, String reason) {
        deductCredit(userId, amount, reason, CreditHistory.ChangeType.PENALTY);
    }

    /**
     * 更新用户信用等级（优化版）
     * 等级划分：
     * - 0-39分：冻结用户（frozen） - 禁止发布和认领，需要通过社区服务恢复
     * - 40-69分：观察用户（observer） - 基本功能可用，每日发布限制
     * - 70-89分：普通用户（normal） - 正常使用所有功能
     * - 90-119分：良好用户（good） - 所有功能 + 优先显示
     * - 120分以上：优秀用户（excellent） - 所有功能 + 优先推荐 + 特殊标识
     *
     * 调整说明：
     * 1. 冻结线从30提高到40，给用户更多缓冲空间
     * 2. 观察期扩大到40-69分，有更多机会改善
     * 3. 普通用户70-89分，新用户初始100分属于良好用户
     * 4. 良好用户90-119分，保持正常使用即可维持
     * 5. 优秀用户120+，需要持续贡献才能达到
     */
    private void updateUserLevel(User user) {
        int score = user.getCreditScore();
        User.UserLevel oldLevel = user.getUserLevel();
        User.UserLevel newLevel;

        if (score < 40) {
            newLevel = User.UserLevel.frozen;
        } else if (score < 70) {
            newLevel = User.UserLevel.observer;
        } else if (score < 90) {
            newLevel = User.UserLevel.normal;
        } else if (score < 120) {
            newLevel = User.UserLevel.good;
        } else {
            newLevel = User.UserLevel.excellent;
        }

        if (oldLevel != newLevel) {
            user.setUserLevel(newLevel);
            log.info("用户 {} 等级从 {} 变更为 {}（当前信用分：{}）",
                     user.getId(), oldLevel, newLevel, score);
        }
    }

    /**
     * 检查并冻结账户（优化版）
     * 根据需求：信用分低于40分，账号自动冻结
     * 注意：由于User实体暂时没有status和freezeCount字段，这里先记录日志
     */
    private void checkAndFreeze(User user) {
        if (user.getCreditScore() < MIN_CREDIT_FREEZE && user.getUserLevel() != User.UserLevel.frozen) {
            user.setUserLevel(User.UserLevel.frozen);
            log.warn("用户 {} 信用分低于 {}，等级已设置为frozen", user.getId(), MIN_CREDIT_FREEZE);
            // TODO: 当User实体添加status和freezeCount字段后，这里需要更新冻结逻辑
        }
    }

    /**
     * 检查用户是否需要警告
     */
    public boolean needsWarning(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));
        return user.getCreditScore() < MIN_CREDIT_WARNING;
    }

    /**
     * 手动调整信用分（管理员功能）
     */
    @Transactional(noRollbackFor = {RuntimeException.class, IllegalArgumentException.class})
    public void adjustCredit(Long userId, int amount, String reason) {
        log.info("管理员调整用户 {} 的信用分: {}, 原因: {}", userId, amount, reason);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));

        int oldScore = user.getCreditScore();
        int newScore = Math.max(0, oldScore + amount);

        user.setCreditScore(newScore);
        updateUserLevel(user);
        userRepository.save(user);

        // 记录信用分变动
        CreditHistory history = new CreditHistory();
        history.setUser(user);
        history.setChangeAmount(amount);
        history.setBalanceAfter(newScore);
        history.setDescription("管理员调整：" + reason);
        history.setChangeType(CreditHistory.ChangeType.SYSTEM);
        creditHistoryRepository.save(history);

        log.info("用户 {} 信用分已调整，从 {} 变更为 {}", userId, oldScore, newScore);
    }
}

