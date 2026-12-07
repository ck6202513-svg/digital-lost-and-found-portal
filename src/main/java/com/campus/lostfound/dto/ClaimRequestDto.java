package com.campus.lostfound.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ClaimRequestDto {

    private Long lostItemId;

    @NotBlank(message = "Please explain why this item belongs to you")
    @Size(min = 10, max = 1500, message = "Explanation must be between 10 and 1500 characters")
    private String ownershipExplanation;

    @NotBlank(message = "Please provide unique identifying details")
    @Size(min = 5, max = 1000, message = "Identifying details must be between 5 and 1000 characters")
    private String identifyingDetails;

    public Long getLostItemId() { return lostItemId; }
    public void setLostItemId(Long lostItemId) { this.lostItemId = lostItemId; }

    public String getOwnershipExplanation() { return ownershipExplanation; }
    public void setOwnershipExplanation(String ownershipExplanation) { this.ownershipExplanation = ownershipExplanation; }

    public String getIdentifyingDetails() { return identifyingDetails; }
    public void setIdentifyingDetails(String identifyingDetails) { this.identifyingDetails = identifyingDetails; }
}
