package com.campus.lostfound.controller;

import com.campus.lostfound.service.ItemService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class HomeController {

    private final ItemService itemService;

    public HomeController(ItemService itemService) {
        this.itemService = itemService;
    }

    @GetMapping({"/", "/home"})
    public String home(Model model) {
        model.addAttribute("totalLost", itemService.countLostItems());
        model.addAttribute("totalFound", itemService.countFoundItems());
        model.addAttribute("totalReturned", itemService.countReturnedItems());
        model.addAttribute("recentItems", itemService.getRecentPublicItems());
        return "index";
    }

    @GetMapping({"/help", "/about", "/contact"})
    public String helpPage() {
        return "help";
    }

    @PostMapping("/contact")
    public String submitContactInquiry(@RequestParam String name,
                                       @RequestParam String email,
                                       @RequestParam String subject,
                                       @RequestParam String message,
                                       RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("successMessage",
                "Thank you, " + name + "! Your campus desk inquiry ('" + subject + "') has been logged. Our Lost & Found office responds within 1 business day.");
        return "redirect:/help";
    }

    @GetMapping("/access-denied")
    public String accessDenied(Model model) {
        model.addAttribute("statusCode", 403);
        model.addAttribute("errorTitle", "Administrator Access Required");
        model.addAttribute("errorMessage", "You are signed in without administrator privileges for this section.");
        return "error/error";
    }
}
