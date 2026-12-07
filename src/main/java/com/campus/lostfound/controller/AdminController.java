package com.campus.lostfound.controller;

import com.campus.lostfound.dto.CategoryDto;
import com.campus.lostfound.entity.*;
import com.campus.lostfound.exception.BadRequestException;
import com.campus.lostfound.security.CustomUserDetails;
import com.campus.lostfound.service.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserService userService;
    private final ItemService itemService;
    private final ClaimService claimService;
    private final CategoryService categoryService;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;

    public AdminController(UserService userService,
                           ItemService itemService,
                           ClaimService claimService,
                           CategoryService categoryService,
                           NotificationService notificationService,
                           ActivityLogService activityLogService) {
        this.userService = userService;
        this.itemService = itemService;
        this.claimService = claimService;
        this.categoryService = categoryService;
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
    }

    @GetMapping("/dashboard")
    public String adminDashboard(Model model) {
        model.addAttribute("totalStudents", userService.countTotalStudents());
        model.addAttribute("totalLost", itemService.countLostItems());
        model.addAttribute("totalFound", itemService.countFoundItems());
        model.addAttribute("totalReturned", itemService.countReturnedItems());
        model.addAttribute("pendingReports", itemService.countPendingApprovals());
        model.addAttribute("pendingClaims", claimService.countPendingClaims());
        model.addAttribute("recentActivities", activityLogService.getRecentSystemActivities());
        model.addAttribute("categoryStats", itemService.getCategoryDistribution());
        model.addAttribute("recentClaims", claimService.searchClaims(null, null, 0, 5).getContent());
        return "admin/dashboard";
    }

    @GetMapping("/students")
    public String manageStudents(@RequestParam(required = false) String keyword,
                                 @RequestParam(defaultValue = "0") int page,
                                 Model model) {
        Page<User> studentsPage = userService.searchStudents(keyword, page, 12);
        model.addAttribute("studentsPage", studentsPage);
        model.addAttribute("students", studentsPage.getContent());
        model.addAttribute("keyword", keyword);
        return "admin/students";
    }

    @PostMapping("/students/{id}/toggle")
    public String toggleStudent(@PathVariable Long id,
                                @AuthenticationPrincipal CustomUserDetails principal,
                                HttpServletRequest request,
                                RedirectAttributes redirectAttributes) {
        User admin = userService.getById(principal.getId());
        User updated = userService.toggleStudentStatus(id, admin, request.getRemoteAddr());
        redirectAttributes.addFlashAttribute("successMessage",
                "Student " + updated.getFullName() + " is now " + (updated.isEnabled() ? "Active" : "Suspended") + ".");
        return "redirect:/admin/students";
    }

    @GetMapping("/items")
    public String manageItems(@RequestParam(required = false) ItemType itemType,
                              @RequestParam(required = false) ApprovalStatus approvalStatus,
                              @RequestParam(required = false) ItemStatus status,
                              @RequestParam(required = false) String keyword,
                              @RequestParam(defaultValue = "0") int page,
                              Model model) {
        Page<Item> itemsPage = itemService.searchAdminItems(itemType, approvalStatus, status, keyword, page, 12);
        model.addAttribute("itemsPage", itemsPage);
        model.addAttribute("items", itemsPage.getContent());
        model.addAttribute("selectedType", itemType);
        model.addAttribute("selectedApproval", approvalStatus);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("keyword", keyword);
        model.addAttribute("allStatuses", ItemStatus.values());
        return "admin/items";
    }

    @PostMapping("/items/{id}/approve")
    public String approveItem(@PathVariable Long id,
                              @AuthenticationPrincipal CustomUserDetails principal,
                              HttpServletRequest request,
                              RedirectAttributes redirectAttributes) {
        User admin = userService.getById(principal.getId());
        Item updated = itemService.updateApprovalStatus(id, ApprovalStatus.APPROVED, admin, request.getRemoteAddr());
        redirectAttributes.addFlashAttribute("successMessage", "Approved report " + updated.getReportCode() + ".");
        return "redirect:/admin/items";
    }

    @PostMapping("/items/{id}/reject")
    public String rejectItem(@PathVariable Long id,
                             @AuthenticationPrincipal CustomUserDetails principal,
                             HttpServletRequest request,
                             RedirectAttributes redirectAttributes) {
        User admin = userService.getById(principal.getId());
        Item updated = itemService.updateApprovalStatus(id, ApprovalStatus.REJECTED, admin, request.getRemoteAddr());
        redirectAttributes.addFlashAttribute("successMessage", "Rejected report " + updated.getReportCode() + ".");
        return "redirect:/admin/items";
    }

    @PostMapping("/items/{id}/status")
    public String updateItemStatus(@PathVariable Long id,
                                   @RequestParam ItemStatus status,
                                   @AuthenticationPrincipal CustomUserDetails principal,
                                   HttpServletRequest request,
                                   RedirectAttributes redirectAttributes) {
        User admin = userService.getById(principal.getId());
        Item updated = itemService.updateItemStatus(id, status, admin, request.getRemoteAddr());
        redirectAttributes.addFlashAttribute("successMessage",
                "Updated " + updated.getReportCode() + " status to " + status.getLabel() + ".");
        return "redirect:/admin/items";
    }

    @PostMapping("/items/{id}/delete")
    public String deleteItem(@PathVariable Long id,
                             @AuthenticationPrincipal CustomUserDetails principal,
                             HttpServletRequest request,
                             RedirectAttributes redirectAttributes) {
        User admin = userService.getById(principal.getId());
        itemService.deleteItem(id, admin, request.getRemoteAddr());
        redirectAttributes.addFlashAttribute("successMessage", "Inappropriate or duplicate report deleted.");
        return "redirect:/admin/items";
    }

    @GetMapping("/claims")
    public String manageClaims(@RequestParam(required = false) ClaimStatus status,
                               @RequestParam(required = false) String keyword,
                               @RequestParam(defaultValue = "0") int page,
                               Model model) {
        Page<Claim> claimsPage = claimService.searchClaims(status, keyword, page, 10);
        model.addAttribute("claimsPage", claimsPage);
        model.addAttribute("claims", claimsPage.getContent());
        model.addAttribute("selectedStatus", status);
        model.addAttribute("keyword", keyword);
        return "admin/claims";
    }

    @PostMapping("/claims/{id}/review")
    public String reviewClaim(@PathVariable Long id,
                              @RequestParam ClaimStatus status,
                              @RequestParam(required = false) String adminNotes,
                              @AuthenticationPrincipal CustomUserDetails principal,
                              HttpServletRequest request,
                              RedirectAttributes redirectAttributes) {
        User admin = userService.getById(principal.getId());
        Claim updated = claimService.reviewClaim(id, status, adminNotes, admin, request.getRemoteAddr());
        redirectAttributes.addFlashAttribute("successMessage",
                "Claim " + updated.getClaimCode() + " updated to " + status.getLabel() + ".");
        return "redirect:/admin/claims";
    }

    @GetMapping("/categories")
    public String manageCategories(Model model) {
        if (!model.containsAttribute("categoryDto")) {
            model.addAttribute("categoryDto", new CategoryDto());
        }
        model.addAttribute("categories", categoryService.getAllCategories());
        return "admin/categories";
    }

    @PostMapping("/categories")
    public String createCategory(@Valid @ModelAttribute("categoryDto") CategoryDto dto,
                                 BindingResult bindingResult,
                                 RedirectAttributes redirectAttributes,
                                 Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("categories", categoryService.getAllCategories());
            return "admin/categories";
        }
        try {
            Category created = categoryService.createCategory(dto);
            redirectAttributes.addFlashAttribute("successMessage", "Category '" + created.getName() + "' added.");
            return "redirect:/admin/categories";
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/admin/categories";
        }
    }

    @PostMapping("/categories/{id}/toggle")
    public String toggleCategory(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        Category updated = categoryService.toggleActive(id);
        redirectAttributes.addFlashAttribute("successMessage",
                "Category '" + updated.getName() + "' is now " + (updated.isActive() ? "Active" : "Disabled") + ".");
        return "redirect:/admin/categories";
    }

    @GetMapping("/notifications")
    public String manageNotifications(Model model) {
        model.addAttribute("students", userService.searchStudents(null, 0, 100).getContent());
        model.addAttribute("recentActivities", activityLogService.getRecentSystemActivities());
        return "admin/notifications";
    }

    @PostMapping("/notifications/broadcast")
    public String broadcastNotification(@RequestParam(required = false) Long targetUserId,
                                        @RequestParam String title,
                                        @RequestParam String message,
                                        @RequestParam(required = false) String relatedUrl,
                                        @AuthenticationPrincipal CustomUserDetails principal,
                                        HttpServletRequest request,
                                        RedirectAttributes redirectAttributes) {
        User admin = userService.getById(principal.getId());
        String cleanUrl = (relatedUrl != null && relatedUrl.startsWith("/")) ? relatedUrl : "/notifications";

        if (targetUserId != null) {
            User target = userService.getById(targetUserId);
            notificationService.notifyUser(target, title.trim(), message.trim(), NotificationType.ADMIN_ALERT, cleanUrl);
            activityLogService.log(admin, "ADMIN_NOTIFY_USER", "NOTIFICATION", target.getId(),
                    "Admin sent direct notification to " + target.getFullName(), request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("successMessage", "Notification sent to " + target.getFullName() + ".");
        } else {
            int count = notificationService.broadcastToAllStudents(title.trim(), message.trim(), cleanUrl);
            activityLogService.log(admin, "ADMIN_BROADCAST", "NOTIFICATION", null,
                    "Admin broadcast announcement '" + title + "' to " + count + " students", request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("successMessage", "Announcement broadcast to " + count + " active students.");
        }
        return "redirect:/admin/notifications";
    }
}
