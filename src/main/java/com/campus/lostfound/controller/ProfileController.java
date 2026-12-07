package com.campus.lostfound.controller;

import com.campus.lostfound.dto.PasswordChangeDto;
import com.campus.lostfound.dto.ProfileUpdateDto;
import com.campus.lostfound.entity.ItemType;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.exception.BadRequestException;
import com.campus.lostfound.security.CustomUserDetails;
import com.campus.lostfound.service.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/profile")
public class ProfileController {

    private final UserService userService;
    private final ItemService itemService;
    private final ClaimService claimService;
    private final ActivityLogService activityLogService;

    public ProfileController(UserService userService,
                             ItemService itemService,
                             ClaimService claimService,
                             ActivityLogService activityLogService) {
        this.userService = userService;
        this.itemService = itemService;
        this.claimService = claimService;
        this.activityLogService = activityLogService;
    }

    @GetMapping
    public String profilePage(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        User user = userService.getById(principal.getId());

        if (!model.containsAttribute("profileUpdateDto")) {
            ProfileUpdateDto profileDto = new ProfileUpdateDto();
            profileDto.setFullName(user.getFullName());
            profileDto.setDepartment(user.getDepartment());
            profileDto.setSemester(user.getSemester());
            profileDto.setPhone(user.getPhone());
            model.addAttribute("profileUpdateDto", profileDto);
        }
        if (!model.containsAttribute("passwordChangeDto")) {
            model.addAttribute("passwordChangeDto", new PasswordChangeDto());
        }

        model.addAttribute("user", user);
        model.addAttribute("lostItems", itemService.getUserItemsByType(user, ItemType.LOST));
        model.addAttribute("foundItems", itemService.getUserItemsByType(user, ItemType.FOUND));
        model.addAttribute("claims", claimService.getClaimsForStudent(user));
        model.addAttribute("activities", activityLogService.getUserActivities(user));
        return "profile/profile";
    }

    @PostMapping("/update")
    public String updateProfile(@Valid @ModelAttribute("profileUpdateDto") ProfileUpdateDto dto,
                                BindingResult bindingResult,
                                @AuthenticationPrincipal CustomUserDetails principal,
                                HttpServletRequest request,
                                RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    bindingResult.getFieldErrors().get(0).getDefaultMessage());
            return "redirect:/profile";
        }
        User user = userService.getById(principal.getId());
        userService.updateProfile(user, dto, request.getRemoteAddr());
        redirectAttributes.addFlashAttribute("successMessage", "Profile updated successfully!");
        return "redirect:/profile";
    }

    @PostMapping("/change-password")
    public String changePassword(@Valid @ModelAttribute("passwordChangeDto") PasswordChangeDto dto,
                                 BindingResult bindingResult,
                                 @AuthenticationPrincipal CustomUserDetails principal,
                                 HttpServletRequest request,
                                 RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    bindingResult.getFieldErrors().get(0).getDefaultMessage());
            return "redirect:/profile";
        }
        try {
            User user = userService.getById(principal.getId());
            userService.changePassword(user, dto, request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("successMessage", "Password changed securely.");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/profile";
    }
}
