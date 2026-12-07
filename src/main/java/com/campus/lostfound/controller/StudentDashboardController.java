package com.campus.lostfound.controller;

import com.campus.lostfound.dto.MatchResultDto;
import com.campus.lostfound.entity.ItemType;
import com.campus.lostfound.entity.Role;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.security.CustomUserDetails;
import com.campus.lostfound.service.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class StudentDashboardController {

    private final UserService userService;
    private final ItemService itemService;
    private final ClaimService claimService;
    private final MatchingService matchingService;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;

    public StudentDashboardController(UserService userService,
                                      ItemService itemService,
                                      ClaimService claimService,
                                      MatchingService matchingService,
                                      NotificationService notificationService,
                                      ActivityLogService activityLogService) {
        this.userService = userService;
        this.itemService = itemService;
        this.claimService = claimService;
        this.matchingService = matchingService;
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        if (principal.getRole() == Role.ROLE_ADMIN) {
            return "redirect:/admin/dashboard";
        }
        User student = userService.getById(principal.getId());

        long myLostCount = itemService.countUserItemsByType(student, ItemType.LOST);
        long myFoundCount = itemService.countUserItemsByType(student, ItemType.FOUND);
        long myPendingClaims = claimService.countUserPendingClaims(student);
        long myReturnedCount = Math.max(
                itemService.countUserReturnedItems(student),
                claimService.countUserReturnedClaims(student)
        );

        List<MatchResultDto> smartMatches = matchingService.findAllMatchesForStudent(student);

        model.addAttribute("student", student);
        model.addAttribute("myLostCount", myLostCount);
        model.addAttribute("myFoundCount", myFoundCount);
        model.addAttribute("myPendingClaims", myPendingClaims);
        model.addAttribute("myReturnedCount", myReturnedCount);
        model.addAttribute("myItems", itemService.getUserItems(student).stream().limit(5).toList());
        model.addAttribute("myClaims", claimService.getClaimsForStudent(student).stream().limit(4).toList());
        model.addAttribute("smartMatches", smartMatches.stream().limit(4).toList());
        model.addAttribute("notifications", notificationService.getRecentNotifications(student));
        model.addAttribute("activities", activityLogService.getUserActivities(student));
        model.addAttribute("categoryStats", itemService.getCategoryDistribution());
        model.addAttribute("campusLostTotal", itemService.countLostItems());
        model.addAttribute("campusFoundTotal", itemService.countFoundItems());
        model.addAttribute("campusReturnedTotal", itemService.countReturnedItems());

        return "student/dashboard";
    }

    @GetMapping("/matches")
    public String smartMatches(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        User student = userService.getById(principal.getId());
        model.addAttribute("matches", matchingService.findAllMatchesForStudent(student));
        model.addAttribute("myLostItems", itemService.getUserItemsByType(student, ItemType.LOST));
        return "items/matches";
    }
}
