package com.campus.lostfound.controller;

import com.campus.lostfound.dto.ClaimRequestDto;
import com.campus.lostfound.dto.ItemReportDto;
import com.campus.lostfound.dto.MatchResultDto;
import com.campus.lostfound.entity.*;
import com.campus.lostfound.exception.BadRequestException;
import com.campus.lostfound.exception.FileStorageException;
import com.campus.lostfound.security.CustomUserDetails;
import com.campus.lostfound.service.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

@Controller
public class ItemController {

    private final ItemService itemService;
    private final CategoryService categoryService;
    private final UserService userService;
    private final MatchingService matchingService;
    private final ClaimService claimService;

    public ItemController(ItemService itemService,
                          CategoryService categoryService,
                          UserService userService,
                          MatchingService matchingService,
                          ClaimService claimService) {
        this.itemService = itemService;
        this.categoryService = categoryService;
        this.userService = userService;
        this.matchingService = matchingService;
        this.claimService = claimService;
    }

    @GetMapping("/report-lost")
    public String reportLostForm(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        if (!model.containsAttribute("itemReportDto")) {
            ItemReportDto dto = new ItemReportDto();
            dto.setItemDate(LocalDate.now());
            if (principal != null) {
                dto.setContactInfo(principal.getEmail());
            }
            model.addAttribute("itemReportDto", dto);
        }
        model.addAttribute("categories", categoryService.getActiveCategories());
        return "items/report-lost";
    }

    @PostMapping("/report-lost")
    public String submitLostReport(@Valid @ModelAttribute("itemReportDto") ItemReportDto dto,
                                   BindingResult bindingResult,
                                   @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                                   @AuthenticationPrincipal CustomUserDetails principal,
                                   HttpServletRequest request,
                                   RedirectAttributes redirectAttributes,
                                   Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("categories", categoryService.getActiveCategories());
            return "items/report-lost";
        }
        try {
            User reporter = userService.getById(principal.getId());
            Item saved = itemService.reportItem(ItemType.LOST, dto, imageFile, reporter, request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Lost item report submitted! Unique Report ID: " + saved.getReportCode());
            return "redirect:/lost-items/" + saved.getId();
        } catch (BadRequestException | FileStorageException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("categories", categoryService.getActiveCategories());
            return "items/report-lost";
        }
    }

    @GetMapping("/report-found")
    public String reportFoundForm(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        if (!model.containsAttribute("itemReportDto")) {
            ItemReportDto dto = new ItemReportDto();
            dto.setItemDate(LocalDate.now());
            if (principal != null) {
                dto.setContactInfo(principal.getEmail());
            }
            model.addAttribute("itemReportDto", dto);
        }
        model.addAttribute("categories", categoryService.getActiveCategories());
        return "items/report-found";
    }

    @PostMapping("/report-found")
    public String submitFoundReport(@Valid @ModelAttribute("itemReportDto") ItemReportDto dto,
                                    BindingResult bindingResult,
                                    @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                                    @AuthenticationPrincipal CustomUserDetails principal,
                                    HttpServletRequest request,
                                    RedirectAttributes redirectAttributes,
                                    Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("categories", categoryService.getActiveCategories());
            return "items/report-found";
        }
        try {
            User reporter = userService.getById(principal.getId());
            Item saved = itemService.reportItem(ItemType.FOUND, dto, imageFile, reporter, request.getRemoteAddr());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Found item registered! Unique Item ID: " + saved.getReportCode());
            return "redirect:/found-items/" + saved.getId();
        } catch (BadRequestException | FileStorageException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("categories", categoryService.getActiveCategories());
            return "items/report-found";
        }
    }

    @GetMapping("/lost-items")
    public String browseLostItems(@RequestParam(required = false) String keyword,
                                  @RequestParam(required = false) Long categoryId,
                                  @RequestParam(required = false) String location,
                                  @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
                                  @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
                                  @RequestParam(required = false) ItemStatus status,
                                  @RequestParam(defaultValue = "newest") String sort,
                                  @RequestParam(defaultValue = "0") int page,
                                  Model model) {
        Page<Item> itemsPage = itemService.browsePublicItems(
                ItemType.LOST, keyword, categoryId, location, dateFrom, dateTo, status, sort, page, 9);

        populateBrowseModel(model, itemsPage, keyword, categoryId, location, dateFrom, dateTo, status, sort);
        model.addAttribute("pageType", "LOST");
        return "items/lost-list";
    }

    @GetMapping("/found-items")
    public String browseFoundItems(@RequestParam(required = false) String keyword,
                                   @RequestParam(required = false) Long categoryId,
                                   @RequestParam(required = false) String location,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
                                   @RequestParam(required = false) ItemStatus status,
                                   @RequestParam(defaultValue = "newest") String sort,
                                   @RequestParam(defaultValue = "0") int page,
                                   Model model) {
        Page<Item> itemsPage = itemService.browsePublicItems(
                ItemType.FOUND, keyword, categoryId, location, dateFrom, dateTo, status, sort, page, 9);

        populateBrowseModel(model, itemsPage, keyword, categoryId, location, dateFrom, dateTo, status, sort);
        model.addAttribute("pageType", "FOUND");
        return "items/found-list";
    }

    @GetMapping({"/lost-items/{id}", "/found-items/{id}"})
    public String viewItemDetails(@PathVariable Long id,
                                  @RequestParam(required = false) Long linkedLostId,
                                  @AuthenticationPrincipal CustomUserDetails principal,
                                  Model model) {
        Item item = itemService.getItemById(id);
        User viewer = principal != null ? userService.getById(principal.getId()) : null;

        boolean isOwnerOrAdmin = viewer != null && (
                viewer.getRole() == Role.ROLE_ADMIN || item.getReporter().getId().equals(viewer.getId())
        );

        if (item.getApprovalStatus() != ApprovalStatus.APPROVED && !isOwnerOrAdmin) {
            throw new BadRequestException("This item report is currently pending moderation review.");
        }

        List<MatchResultDto> potentialMatches = matchingService.findMatchesForItem(item);
        boolean alreadyClaimedByViewer = false;
        boolean canSubmitClaim = false;

        if (viewer != null && item.getItemType() == ItemType.FOUND
                && item.getApprovalStatus() == ApprovalStatus.APPROVED
                && item.getStatus() != ItemStatus.CLAIMED
                && item.getStatus() != ItemStatus.RETURNED
                && !item.getReporter().getId().equals(viewer.getId())) {
            alreadyClaimedByViewer = claimService.hasUserActiveClaimForItem(item, viewer);
            canSubmitClaim = !alreadyClaimedByViewer && viewer.getRole() == Role.ROLE_STUDENT;
        }

        if (!model.containsAttribute("claimRequestDto")) {
            ClaimRequestDto claimDto = new ClaimRequestDto();
            claimDto.setLostItemId(linkedLostId);
            model.addAttribute("claimRequestDto", claimDto);
        }

        if (viewer != null && viewer.getRole() == Role.ROLE_STUDENT) {
            model.addAttribute("myLostItems", itemService.getUserItemsByType(viewer, ItemType.LOST));
        }

        model.addAttribute("item", item);
        model.addAttribute("isOwnerOrAdmin", isOwnerOrAdmin);
        model.addAttribute("potentialMatches", potentialMatches);
        model.addAttribute("canSubmitClaim", canSubmitClaim);
        model.addAttribute("alreadyClaimedByViewer", alreadyClaimedByViewer);
        return "items/detail";
    }

    @PostMapping("/items/{id}/delete")
    public String deleteOwnItem(@PathVariable Long id,
                                @AuthenticationPrincipal CustomUserDetails principal,
                                HttpServletRequest request,
                                RedirectAttributes redirectAttributes) {
        User actor = userService.getById(principal.getId());
        itemService.deleteItem(id, actor, request.getRemoteAddr());
        redirectAttributes.addFlashAttribute("successMessage", "Item report removed successfully.");
        return actor.getRole() == Role.ROLE_ADMIN ? "redirect:/admin/items" : "redirect:/profile";
    }

    private void populateBrowseModel(Model model,
                                     Page<Item> itemsPage,
                                     String keyword,
                                     Long categoryId,
                                     String location,
                                     LocalDate dateFrom,
                                     LocalDate dateTo,
                                     ItemStatus status,
                                     String sort) {
        model.addAttribute("itemsPage", itemsPage);
        model.addAttribute("items", itemsPage.getContent());
        model.addAttribute("categories", categoryService.getActiveCategories());
        model.addAttribute("locations", itemService.getDistinctCampusLocations());
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedCategoryId", categoryId);
        model.addAttribute("selectedLocation", location);
        model.addAttribute("dateFrom", dateFrom);
        model.addAttribute("dateTo", dateTo);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("sort", sort);
    }
}
