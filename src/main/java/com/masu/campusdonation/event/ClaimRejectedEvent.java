package com.masu.campusdonation.event;

public class ClaimRejectedEvent {
    private Long claimId;
    private Long applicantId;
    private String itemTitle;
    private String donorName;
    private String rejectionReason;

    public ClaimRejectedEvent(Long claimId, Long applicantId, String itemTitle, String donorName, String rejectionReason) {
        this.claimId = claimId;
        this.applicantId = applicantId;
        this.itemTitle = itemTitle;
        this.donorName = donorName;
        this.rejectionReason = rejectionReason;
    }

    public Long getClaimId() {
        return claimId;
    }

    public Long getApplicantId() {
        return applicantId;
    }

    public String getItemTitle() {
        return itemTitle;
    }

    public String getDonorName() {
        return donorName;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }
}