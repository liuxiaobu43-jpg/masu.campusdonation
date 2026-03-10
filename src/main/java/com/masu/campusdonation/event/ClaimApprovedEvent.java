package com.masu.campusdonation.event;

public class ClaimApprovedEvent {
    private Long claimId;
    private Long applicantId;
    private String itemTitle;
    private String itemImage;
    private Long donorId;
    private String donorName;

    public ClaimApprovedEvent() {
    }

    public ClaimApprovedEvent(Long claimId, Long applicantId, String itemTitle, String itemImage, Long donorId, String donorName) {
        this.claimId = claimId;
        this.applicantId = applicantId;
        this.itemTitle = itemTitle;
        this.itemImage = itemImage;
        this.donorId = donorId;
        this.donorName = donorName;
    }

    public Long getClaimId() {
        return claimId;
    }

    public void setClaimId(Long claimId) {
        this.claimId = claimId;
    }

    public Long getApplicantId() {
        return applicantId;
    }

    public void setApplicantId(Long applicantId) {
        this.applicantId = applicantId;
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

    public Long getDonorId() {
        return donorId;
    }

    public void setDonorId(Long donorId) {
        this.donorId = donorId;
    }

    public String getDonorName() {
        return donorName;
    }

    public void setDonorName(String donorName) {
        this.donorName = donorName;
    }
}