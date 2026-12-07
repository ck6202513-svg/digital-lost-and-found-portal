package com.campus.lostfound.service;

import com.campus.lostfound.dto.ClaimRequestDto;
import com.campus.lostfound.entity.*;
import com.campus.lostfound.exception.BadRequestException;
import com.campus.lostfound.exception.ResourceNotFoundException;
import com.campus.lostfound.repository.ClaimRepository;
import com.campus.lostfound.repository.ItemRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;
import java.util.UUID;

@Service
public class ClaimService {

    private final ClaimRepository claimRepository;
    private final ItemRepository itemRepository;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;

    public ClaimService(ClaimRepository claimRepository,
                        ItemRepository itemRepository,
                        NotificationService notificationService,
                        ActivityLogService activityLogService) {
        this.claimRepository = claimRepository;
        this.itemRepository = itemRepository;
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
    }

    @Transactional
    public Claim submitClaim(Long foundItemId, ClaimRequestDto dto, User claimant, String ipAddress) {
        Item foundItem = itemRepository.findById(foundItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Found item not found with ID: " + foundItemId));

        if (foundItem.getItemType() != ItemType.FOUND) {
            throw new BadRequestException("Claims can only be submitted on found items.");
        }
        if (foundItem.getApprovalStatus() != ApprovalStatus.APPROVED) {
            throw new BadRequestException("This item report is not yet approved for claims.");
        }
        if (foundItem.getStatus() == ItemStatus.CLAIMED || foundItem.getStatus() == ItemStatus.RETURNED) {
            throw new BadRequestException("This item has already been claimed or returned to its owner.");
        }
        if (foundItem.getReporter().getId().equals(claimant.getId())) {
            throw new BadRequestException("You cannot submit a claim on an item you reported as found.");
        }

        boolean hasActiveClaim = claimRepository.existsByItemAndClaimantAndStatusIn(
                foundItem,
                claimant,
                List.of(ClaimStatus.PENDING, ClaimStatus.UNDER_REVIEW, ClaimStatus.APPROVED)
        );
        if (hasActiveClaim) {
            throw new BadRequestException("You already have an active claim request for this item.");
        }

        Item linkedLostItem = null;
        if (dto.getLostItemId() != null) {
            linkedLostItem = itemRepository.findById(dto.getLostItemId()).orElse(null);
            if (linkedLostItem != null && !linkedLostItem.getReporter().getId().equals(claimant.getId())) {
                linkedLostItem = null;
            }
        }

        Claim claim = new Claim();
        claim.setClaimCode(generateUniqueClaimCode());
        claim.setItem(foundItem);
        claim.setClaimant(claimant);
        claim.setLostItem(linkedLostItem);
        claim.setOwnershipExplanation(dto.getOwnershipExplanation().trim());
        claim.setIdentifyingDetails(dto.getIdentifyingDetails().trim());
        claim.setStatus(ClaimStatus.PENDING);

        Claim saved = claimRepository.save(claim);

        if (foundItem.getStatus() == ItemStatus.FOUND) {
            foundItem.setStatus(ItemStatus.CLAIM_PENDING);
            itemRepository.save(foundItem);
        }

        notificationService.notifyAllAdmins(
                "New Claim Request: " + saved.getClaimCode(),
                claimant.getFullName() + " (" + claimant.getStudentId() + ") submitted a claim for found item '" + foundItem.getTitle() + "'.",
                NotificationType.SYSTEM,
                "/admin/claims"
        );

        activityLogService.log(claimant, "CLAIM_SUBMIT", "CLAIM", saved.getId(),
                claimant.getFullName() + " submitted claim " + saved.getClaimCode() + " for " + foundItem.getReportCode(),
                ipAddress);

        return saved;
    }

    @Transactional
    public Claim reviewClaim(Long claimId,
                             ClaimStatus newStatus,
                             String adminNotes,
                             User admin,
                             String ipAddress) {
        if (admin.getRole() != Role.ROLE_ADMIN) {
            throw new BadRequestException("Only authorized administrators can review claim requests.");
        }
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim request not found with ID: " + claimId));

        Item foundItem = claim.getItem();
        claim.setStatus(newStatus);
        claim.setAdminNotes(adminNotes != null ? adminNotes.trim() : null);
        claim.setReviewedBy(admin);
        claim.setReviewedAt(LocalDateTime.now());
        Claim saved = claimRepository.save(claim);

        switch (newStatus) {
            case UNDER_REVIEW -> {
                foundItem.setStatus(ItemStatus.UNDER_REVIEW);
                itemRepository.save(foundItem);
                notificationService.notifyUser(
                        claim.getClaimant(),
                        "Claim Under Review (" + claim.getClaimCode() + ")",
                        "Your claim for '" + foundItem.getTitle() + "' is currently under verification by the Campus Lost & Found Desk.",
                        NotificationType.STATUS_UPDATE,
                        "/claims/my-claims"
                );
            }
            case APPROVED -> {
                foundItem.setStatus(ItemStatus.CLAIMED);
                itemRepository.save(foundItem);
                if (claim.getLostItem() != null) {
                    Item lost = claim.getLostItem();
                    lost.setStatus(ItemStatus.FOUND);
                    itemRepository.save(lost);
                }
                notificationService.notifyUser(
                        claim.getClaimant(),
                        "Claim Approved! (" + claim.getClaimCode() + ")",
                        "Your ownership claim for '" + foundItem.getTitle() + "' has been approved. Please visit the Student Affairs Lost & Found Desk with your Campus ID to collect it."
                                + (adminNotes != null && !adminNotes.isBlank() ? " Note: " + adminNotes : ""),
                        NotificationType.CLAIM_APPROVED,
                        "/claims/my-claims"
                );
                notificationService.notifyUser(
                        foundItem.getReporter(),
                        "Found Item Claim Verified",
                        "The item you found ('" + foundItem.getTitle() + "', " + foundItem.getReportCode() + ") has an approved owner claim and is being processed for handover.",
                        NotificationType.STATUS_UPDATE,
                        "/found-items/" + foundItem.getId()
                );
            }
            case REJECTED -> {
                long remainingActive = claimRepository.countByItemAndStatusIn(
                        foundItem, List.of(ClaimStatus.PENDING, ClaimStatus.UNDER_REVIEW, ClaimStatus.APPROVED));
                if (remainingActive == 0) {
                    foundItem.setStatus(ItemStatus.FOUND);
                    itemRepository.save(foundItem);
                }
                notificationService.notifyUser(
                        claim.getClaimant(),
                        "Claim Request Rejected (" + claim.getClaimCode() + ")",
                        "Your claim for '" + foundItem.getTitle() + "' could not be verified."
                                + (adminNotes != null && !adminNotes.isBlank() ? " Reason: " + adminNotes : ""),
                        NotificationType.CLAIM_REJECTED,
                        "/claims/my-claims"
                );
            }
            case RETURNED -> {
                foundItem.setStatus(ItemStatus.RETURNED);
                itemRepository.save(foundItem);
                if (claim.getLostItem() != null) {
                    Item lost = claim.getLostItem();
                    lost.setStatus(ItemStatus.RETURNED);
                    itemRepository.save(lost);
                }
                notificationService.notifyUser(
                        claim.getClaimant(),
                        "Item Successfully Returned (" + claim.getClaimCode() + ")",
                        "Your claim '" + claim.getClaimCode() + "' for '" + foundItem.getTitle() + "' is now marked as Returned. Thank you for using the Campus Lost & Found Portal!",
                        NotificationType.STATUS_UPDATE,
                        "/claims/my-claims"
                );
                notificationService.notifyUser(
                        foundItem.getReporter(),
                        "Found Item Returned to Owner!",
                        "Great news — '" + foundItem.getTitle() + "' (" + foundItem.getReportCode() + ") has been successfully returned to its owner!",
                        NotificationType.STATUS_UPDATE,
                        "/found-items/" + foundItem.getId()
                );
            }
            case PENDING -> {
                foundItem.setStatus(ItemStatus.CLAIM_PENDING);
                itemRepository.save(foundItem);
            }
        }

        activityLogService.log(admin, "ADMIN_CLAIM_" + newStatus.name(), "CLAIM", saved.getId(),
                "Admin set claim " + saved.getClaimCode() + " status to " + newStatus.getLabel(), ipAddress);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Claim> getClaimsForStudent(User student) {
        return claimRepository.findByClaimantOrderByCreatedAtDesc(student);
    }

    @Transactional(readOnly = true)
    public Page<Claim> searchClaims(ClaimStatus status, String keyword, int page, int size) {
        return claimRepository.searchClaims(status, keyword, PageRequest.of(Math.max(0, page), size));
    }

    @Transactional(readOnly = true)
    public long countPendingClaims() {
        return claimRepository.countByStatus(ClaimStatus.PENDING) + claimRepository.countByStatus(ClaimStatus.UNDER_REVIEW);
    }

    @Transactional(readOnly = true)
    public long countUserPendingClaims(User student) {
        return claimRepository.countByClaimantAndStatusIn(student, List.of(ClaimStatus.PENDING, ClaimStatus.UNDER_REVIEW));
    }

    @Transactional(readOnly = true)
    public long countUserReturnedClaims(User student) {
        return claimRepository.countByClaimantAndStatus(student, ClaimStatus.RETURNED);
    }

    @Transactional(readOnly = true)
    public boolean hasUserActiveClaimForItem(Item item, User student) {
        return claimRepository.existsByItemAndClaimantAndStatusIn(
                item, student, List.of(ClaimStatus.PENDING, ClaimStatus.UNDER_REVIEW, ClaimStatus.APPROVED));
    }

    private String generateUniqueClaimCode() {
        String year = String.valueOf(Year.now().getValue());
        for (int i = 0; i < 10; i++) {
            String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 5).toUpperCase();
            String code = "CLM-" + year + "-" + suffix;
            if (claimRepository.findByClaimCode(code).isEmpty()) {
                return code;
            }
        }
        return "CLM-" + year + "-" + System.currentTimeMillis();
    }
}
