package com.campus.lostfound.controller;

import com.campus.lostfound.dto.ClaimRequestDto;
import com.campus.lostfound.entity.Claim;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.exception.BadRequestException;
import com.campus.lostfound.security.CustomUserDetails;
import com.campus.lostfound.service.ClaimService;
import com.campus.lostfound.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/claims")
public class ClaimController {

    private final ClaimService claimService;
    private final UserService userService;

    public ClaimController(ClaimService claimService, UserService userService) {
        this.claimService = claimService;
        this.userService = userService;
    }

    @PostMapping("/submit/{itemId}")
    public String submitClaim(@PathVariable Long itemId,
                              @Valid @ModelAttribute("claimRequestDto") ClaimRequestDto dto,
                              BindingResult bindingResult,
                              @AuthenticationPrincipal CustomUserDetails principal,
                              HttpServletRequest request,
                              RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    bindingResult.getFieldErrors().get(0).getDefaultMessage());
            return "redirect:/found-items/" + itemId;
        }
        try {
            User claimant = userService.getById(principal.getId());
            Claim saved = claimService.submitClaim(itemId, dto, claimant, request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Claim request " + saved.getClaimCode() + " submitted! Campus administration will verify your ownership details.");
            return "redirect:/claims/my-claims";
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/found-items/" + itemId;
        }
    }

    @GetMapping("/my-claims")
    public String myClaims(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        User student = userService.getById(principal.getId());
        model.addAttribute("claims", claimService.getClaimsForStudent(student));
        return "claims/my-claims";
    }
}
