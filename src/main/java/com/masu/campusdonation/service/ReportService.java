package com.masu.campusdonation.service;

import com.masu.campusdonation.dto.ReportRequest;
import com.masu.campusdonation.dto.ReportResponse;
import com.masu.campusdonation.entity.Item;
import com.masu.campusdonation.entity.Notification;
import com.masu.campusdonation.entity.Report;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.ItemRepository;
import com.masu.campusdonation.repository.ReportRepository;
import com.masu.campusdonation.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReportService {

    @Autowired
    private ReportRepository reportRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private ItemRepository itemRepository;
    @Autowired
    private CreditService creditService;
    @Autowired
    private NotificationService notificationService;

    // 举报原因与扣分映射
    private static final Map<String, Integer> PENALTY_MAP = new HashMap<>();
    static {
        PENALTY_MAP.put("ABUSE_LANGUAGE", -10);      // 辱骂/不当言论
        PENALTY_MAP.put("SPAM_HARASS", -15);         // 广告骚扰
        PENALTY_MAP.put("FAKE_INFO", -20);            // 虚假/钓鱼信息
        PENALTY_MAP.put("OFFLINE_DEAL", -25);         // 违规收费/私下交易
        PENALTY_MAP.put("NO_SHOW", -25);              // 恶意放鸽子/毁约
        PENALTY_MAP.put("MISLEAD_ITEM", -30);         // 描述不符/疑似违禁
    }

    @Transactional
    public ReportResponse submit(Long reporterId, ReportRequest request) {
        Report report = new Report();
        report.setReporterId(reporterId);
        report.setTargetType(Report.TargetType.valueOf(request.getTargetType().toUpperCase()));
        report.setTargetId(request.getTargetId());
        report.setReasonCode(request.getReasonCode());
        report.setReasonText(request.getReasonText());
        if (request.getEvidenceUrls() != null) {
            report.setEvidenceUrls(String.join(",", request.getEvidenceUrls()));
        }
        report.setStatus(Report.Status.PENDING);
        reportRepository.save(report);
        return toResponse(report);
    }

    public Page<ReportResponse> list(Report.Status status, Pageable pageable) {
        Page<Report> page = status == null ? reportRepository.findAll(pageable) : reportRepository.findByStatus(status, pageable);
        return page.map(this::toResponse);
    }

    @Transactional
    public ReportResponse approve(Long reportId, Long adminId, String auditNote) {
        Report report = reportRepository.findById(reportId).orElseThrow(() -> new IllegalArgumentException("举报不存在"));
        if (report.getStatus() != Report.Status.PENDING) {
            throw new IllegalStateException("已审核，无法重复操作");
        }
        int penalty = PENALTY_MAP.getOrDefault(report.getReasonCode(), -10);
        report.setPenaltyScore(penalty);
        report.setAuditNote(auditNote);
        report.setAuditedBy(adminId);
        report.setStatus(Report.Status.APPROVED);
        report.setAuditedAt(java.time.LocalDateTime.now());

        Long penalizeUserId = resolveTargetUser(report);
        if (penalizeUserId != null) {
            creditService.deductCreditForReport(penalizeUserId, Math.abs(penalty), auditNote != null ? auditNote : "举报处罚");
            // 扣分后推送系统通知
            String content = String.format("经核实，您因涉嫌“%s”，扣除%d分作为惩罚", report.getReasonCode(), Math.abs(penalty));
            notificationService.createNotification(
                    penalizeUserId,
                    Notification.Type.credit,
                    "信用分扣除",
                    content,
                    report.getId()
            );
        }
        reportRepository.save(report);
        return toResponse(report);
    }

    @Transactional
    public ReportResponse reject(Long reportId, Long adminId, String auditNote) {
        Report report = reportRepository.findById(reportId).orElseThrow(() -> new IllegalArgumentException("举报不存在"));
        if (report.getStatus() != Report.Status.PENDING) {
            throw new IllegalStateException("已审核，无法重复操作");
        }
        report.setStatus(Report.Status.REJECTED);
        report.setAuditedBy(adminId);
        report.setAuditNote(auditNote);
        report.setAuditedAt(java.time.LocalDateTime.now());
        reportRepository.save(report);
        return toResponse(report);
    }

    private Long resolveTargetUser(Report report) {
        if (report.getTargetType() == Report.TargetType.USER) {
            return report.getTargetId();
        }
        if (report.getTargetType() == Report.TargetType.ITEM) {
            Item item = itemRepository.findById(report.getTargetId()).orElse(null);
            return item != null && item.getUser() != null ? item.getUser().getId() : null;
        }
        return null;
    }

    private ReportResponse toResponse(Report report) {
        List<String> urls = null;
        if (report.getEvidenceUrls() != null && !report.getEvidenceUrls().isEmpty()) {
            urls = List.of(report.getEvidenceUrls().split(","));
        }
        String reporterName = null;
        String targetName = null;
        User reporter = null;
        if (report.getReporterId() != null) {
            reporter = userRepository.findById(report.getReporterId()).orElse(null);
        }
        if (reporter != null) {
            reporterName = reporter.getUsername();
        }
        if (report.getTargetType() == Report.TargetType.USER) {
            User targetUser = userRepository.findById(report.getTargetId()).orElse(null);
            if (targetUser != null) {
                targetName = targetUser.getUsername();
            }
        } else if (report.getTargetType() == Report.TargetType.ITEM) {
            Item targetItem = itemRepository.findById(report.getTargetId()).orElse(null);
            if (targetItem != null) {
                targetName = targetItem.getTitle();
            }
        }
        return new ReportResponse(
                report.getId(),
                report.getTargetType(),
                report.getTargetId(),
                report.getReporterId(),
                reporterName,
                targetName,
                report.getReasonCode(),
                report.getReasonText(),
                urls,
                report.getStatus(),
                report.getPenaltyScore(),
                report.getAuditNote(),
                report.getAuditedBy(),
                report.getAuditedAt(),
                report.getCreatedAt()
        );
    }
}
