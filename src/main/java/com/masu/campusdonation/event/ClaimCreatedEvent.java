package com.masu.campusdonation.event;

public class ClaimCreatedEvent {
    private Long claimId;
    private Long donorId;
    private String itemTitle;
    private String itemImage;
    private Long applicantId;
    private String applicantName;

    public ClaimCreatedEvent() {
    }

    public ClaimCreatedEvent(Long claimId, Long donorId, String itemTitle, String itemImage, Long applicantId, String applicantName) {
        this.claimId = claimId;
        this.donorId = donorId;
        this.itemTitle = itemTitle;
        this.itemImage = itemImage;
        this.applicantId = applicantId;
        this.applicantName = applicantName;
    }

    public Long getClaimId() {
        return claimId;
    }

    public void setClaimId(Long claimId) {
        this.claimId = claimId;
    }

    public Long getDonorId() {
        return donorId;
    }

    public void setDonorId(Long donorId) {
        this.donorId = donorId;
    }

    public String getItemTitle() {
        return itemTitle;
    }

    public void setItemTitle(String itemTitle) {
        this.itemTitle = itemTitle;
    }

    public String getItemImage() {
        return itemImage;
    }

    public void setItemImage(String itemImage) {
        this.itemImage = itemImage;
    }

    public Long getApplicantId() {
        return applicantId;
    }

    public void setApplicantId(Long applicantId) {
        this.applicantId = applicantId;
    }

    public String getApplicantName() {
        return applicantName;
    }

    public void setApplicantName(String applicantName) {
        this.applicantName = applicantName;
    }
}