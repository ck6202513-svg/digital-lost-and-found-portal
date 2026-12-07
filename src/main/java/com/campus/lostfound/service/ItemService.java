package com.campus.lostfound.service;

import com.campus.lostfound.dto.ItemReportDto;
import com.campus.lostfound.entity.*;
import com.campus.lostfound.exception.BadRequestException;
import com.campus.lostfound.exception.ResourceNotFoundException;
import com.campus.lostfound.repository.ItemRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.Year;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ItemService {

    private final ItemRepository itemRepository;
    private final CategoryService categoryService;
    private final FileStorageService fileStorageService;
    private final MatchingService matchingService;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;

    public ItemService(ItemRepository itemRepository,
                       CategoryService categoryService,
                       FileStorageService fileStorageService,
                       MatchingService matchingService,
                       NotificationService notificationService,
                       ActivityLogService activityLogService) {
        this.itemRepository = itemRepository;
        this.categoryService = categoryService;
        this.fileStorageService = fileStorageService;
        this.matchingService = matchingService;
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
    }

    @Transactional
    public Item reportItem(ItemType itemType,
                           ItemReportDto dto,
                           MultipartFile imageFile,
                           User reporter,
                           String ipAddress) {
        String cleanTitle = dto.getTitle().trim();
        if (itemRepository.existsByReporterAndItemTypeAndTitleIgnoreCaseAndItemDate(
                reporter, itemType, cleanTitle, dto.getItemDate())) {
            throw new BadRequestException("A matching " + itemType.getLabel().toLowerCase()
                    + " report for '" + cleanTitle + "' on " + dto.getItemDate() + " has already been submitted.");
        }

        Category category = categoryService.getById(dto.getCategoryId());
        String uploadedPath = fileStorageService.storeImage(imageFile);

        Item item = new Item();
        item.setReportCode(generateUniqueReportCode(itemType));
        item.setItemType(itemType);
        item.setTitle(cleanTitle);
        item.setCategory(category);
        item.setDescription(dto.getDescription().trim());
        item.setItemDate(dto.getItemDate());
        item.setLocation(dto.getLocation().trim());
        item.setImagePath(uploadedPath);
        item.setIdentifyingInfo(dto.getIdentifyingInfo() != null ? dto.getIdentifyingInfo().trim() : null);
        item.setContactInfo(dto.getContactInfo() != null && !dto.getContactInfo().isBlank()
                ? dto.getContactInfo().trim()
                : reporter.getEmail());
        item.setStatus(itemType == ItemType.LOST ? ItemStatus.LOST : ItemStatus.FOUND);
        item.setApprovalStatus(ApprovalStatus.APPROVED);
        item.setReporter(reporter);

        Item saved = itemRepository.save(item);

        activityLogService.log(
                reporter,
                itemType == ItemType.LOST ? "REPORT_LOST" : "REPORT_FOUND",
                "ITEM",
                saved.getId(),
                reporter.getFullName() + " reported " + itemType.name().toLowerCase() + " item: " + saved.getTitle() + " (" + saved.getReportCode() + ")",
                ipAddress
        );

        notificationService.notifyAllAdmins(
                "New " + itemType.getLabel() + " Submitted",
                reporter.getFullName() + " (" + reporter.getStudentId() + ") submitted " + saved.getReportCode() + ": " + saved.getTitle(),
                NotificationType.SYSTEM,
                "/admin/items"
        );

        matchingService.scanAndNotifyMatches(saved);
        return saved;
    }

    @Transactional(readOnly = true)
    public Item getItemById(Long id) {
        return itemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Item report not found with ID: " + id));
    }

    @Transactional(readOnly = true)
    public Page<Item> browsePublicItems(ItemType itemType,
                                        String keyword,
                                        Long categoryId,
                                        String location,
                                        LocalDate dateFrom,
                                        LocalDate dateTo,
                                        ItemStatus status,
                                        String sortBy,
                                        int page,
                                        int size) {
        Sort sort = switch (sortBy != null ? sortBy : "newest") {
            case "oldest" -> Sort.by(Sort.Direction.ASC, "itemDate").and(Sort.by(Sort.Direction.ASC, "id"));
            case "title_asc" -> Sort.by(Sort.Direction.ASC, "title");
            case "title_desc" -> Sort.by(Sort.Direction.DESC, "title");
            default -> Sort.by(Sort.Direction.DESC, "createdAt");
        };
        Pageable pageable = PageRequest.of(Math.max(0, page), size, sort);
        return itemRepository.searchPublicItems(
                itemType,
                emptyToNull(keyword),
                categoryId,
                emptyToNull(location),
                dateFrom,
                dateTo,
                status,
                pageable
        );
    }

    @Transactional(readOnly = true)
    public Page<Item> searchAdminItems(ItemType itemType,
                                       ApprovalStatus approvalStatus,
                                       ItemStatus status,
                                       String keyword,
                                       int page,
                                       int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return itemRepository.searchAdminItems(itemType, approvalStatus, status, emptyToNull(keyword), pageable);
    }

    @Transactional(readOnly = true)
    public List<Item> getRecentPublicItems() {
        return itemRepository.findTop6ByApprovalStatusOrderByCreatedAtDesc(ApprovalStatus.APPROVED);
    }

    @Transactional(readOnly = true)
    public List<Item> getUserItems(User user) {
        return itemRepository.findByReporterOrderByCreatedAtDesc(user);
    }

    @Transactional(readOnly = true)
    public List<Item> getUserItemsByType(User user, ItemType type) {
        return itemRepository.findByReporterAndItemTypeOrderByCreatedAtDesc(user, type);
    }

    @Transactional(readOnly = true)
    public List<String> getDistinctCampusLocations() {
        return itemRepository.findDistinctApprovedLocations();
    }

    @Transactional
    public Item updateApprovalStatus(Long itemId, ApprovalStatus approvalStatus, User admin, String ipAddress) {
        Item item = getItemById(itemId);
        item.setApprovalStatus(approvalStatus);
        Item saved = itemRepository.save(item);

        notificationService.notifyUser(
                item.getReporter(),
                "Item Report " + approvalStatus.getLabel(),
                "Your report '" + item.getTitle() + "' (" + item.getReportCode() + ") has been marked as " + approvalStatus.getLabel() + ".",
                NotificationType.STATUS_UPDATE,
                (item.getItemType() == ItemType.LOST ? "/lost-items/" : "/found-items/") + item.getId()
        );

        if (approvalStatus == ApprovalStatus.APPROVED) {
            matchingService.scanAndNotifyMatches(saved);
        }

        activityLogService.log(admin, "ADMIN_APPROVAL_UPDATE", "ITEM", saved.getId(),
                "Admin set approval status of " + saved.getReportCode() + " to " + approvalStatus.name(), ipAddress);
        return saved;
    }

    @Transactional
    public Item updateItemStatus(Long itemId, ItemStatus newStatus, User admin, String ipAddress) {
        Item item = getItemById(itemId);
        item.setStatus(newStatus);
        Item saved = itemRepository.save(item);

        notificationService.notifyUser(
                item.getReporter(),
                "Item Status Updated: " + newStatus.getLabel(),
                "Status for your report '" + item.getTitle() + "' (" + item.getReportCode() + ") changed to " + newStatus.getLabel() + ".",
                NotificationType.STATUS_UPDATE,
                (item.getItemType() == ItemType.LOST ? "/lost-items/" : "/found-items/") + item.getId()
        );

        activityLogService.log(admin, "ADMIN_ITEM_STATUS", "ITEM", saved.getId(),
                "Admin updated status of " + saved.getReportCode() + " to " + newStatus.getLabel(), ipAddress);
        return saved;
    }

    @Transactional
    public void deleteItem(Long itemId, User actor, String ipAddress) {
        Item item = getItemById(itemId);
        if (actor.getRole() != Role.ROLE_ADMIN && !item.getReporter().getId().equals(actor.getId())) {
            throw new BadRequestException("You are not authorized to delete this item report.");
        }
        String code = item.getReportCode();
        String title = item.getTitle();
        fileStorageService.deleteIfUploaded(item.getImagePath());
        itemRepository.delete(item);
        activityLogService.log(actor, "ITEM_DELETE", "ITEM", itemId,
                actor.getFullName() + " deleted item report " + code + " (" + title + ")", ipAddress);
    }

    @Transactional(readOnly = true)
    public long countLostItems() {
        return itemRepository.countByItemType(ItemType.LOST);
    }

    @Transactional(readOnly = true)
    public long countFoundItems() {
        return itemRepository.countByItemType(ItemType.FOUND);
    }

    @Transactional(readOnly = true)
    public long countReturnedItems() {
        return itemRepository.countByStatus(ItemStatus.RETURNED);
    }

    @Transactional(readOnly = true)
    public long countPendingApprovals() {
        return itemRepository.countByApprovalStatus(ApprovalStatus.PENDING);
    }

    @Transactional(readOnly = true)
    public long countUserItemsByType(User user, ItemType type) {
        return itemRepository.countByReporterAndItemType(user, type);
    }

    @Transactional(readOnly = true)
    public long countUserReturnedItems(User user) {
        return itemRepository.countByReporterAndStatus(user, ItemStatus.RETURNED);
    }

    @Transactional(readOnly = true)
    public Map<String, Long> getCategoryDistribution() {
        Map<String, Long> map = new LinkedHashMap<>();
        for (Object[] row : itemRepository.countItemsByCategory()) {
            map.put((String) row[0], (Long) row[1]);
        }
        return map;
    }

    private String generateUniqueReportCode(ItemType type) {
        String prefix = type == ItemType.LOST ? "LST" : "FND";
        String year = String.valueOf(Year.now().getValue());
        for (int i = 0; i < 10; i++) {
            String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 5).toUpperCase();
            String code = prefix + "-" + year + "-" + suffix;
            if (itemRepository.findByReportCode(code).isEmpty()) {
                return code;
            }
        }
        return prefix + "-" + year + "-" + System.currentTimeMillis();
    }

    private String emptyToNull(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }
}
