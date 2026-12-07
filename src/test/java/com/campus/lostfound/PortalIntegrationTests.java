package com.campus.lostfound;

import com.campus.lostfound.dto.ClaimRequestDto;
import com.campus.lostfound.dto.ItemReportDto;
import com.campus.lostfound.dto.MatchResultDto;
import com.campus.lostfound.entity.*;
import com.campus.lostfound.repository.*;
import com.campus.lostfound.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PortalIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdminProfileRepository adminProfileRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private ClaimRepository claimRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private ItemService itemService;

    @Autowired
    private ClaimService claimService;

    @Autowired
    private MatchingService matchingService;

    @Test
    void seededDatabaseHasAllRequiredEntities() {
        assertThat(categoryRepository.count()).isGreaterThanOrEqualTo(11);
        assertThat(userRepository.countByRole(Role.ROLE_ADMIN)).isGreaterThanOrEqualTo(1);
        assertThat(userRepository.countByRole(Role.ROLE_STUDENT)).isGreaterThanOrEqualTo(3);
        assertThat(adminProfileRepository.count()).isGreaterThanOrEqualTo(1);
        assertThat(itemRepository.count()).isGreaterThanOrEqualTo(10);
        assertThat(claimRepository.count()).isGreaterThanOrEqualTo(2);
    }

    @Test
    void publicPagesRenderSuccessfully() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Lost Something?")));
        mockMvc.perform(get("/lost-items")).andExpect(status().isOk());
        mockMvc.perform(get("/found-items")).andExpect(status().isOk());
        mockMvc.perform(get("/help")).andExpect(status().isOk());
        mockMvc.perform(get("/login")).andExpect(status().isOk());
        mockMvc.perform(get("/register")).andExpect(status().isOk());
    }

    @Test
    void securityProtectsStudentAndAdminRoutes() throws Exception {
        mockMvc.perform(get("/dashboard")).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/report-lost")).andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/admin/dashboard")).andExpect(status().is3xxRedirection());
    }

    @Test
    void studentRegistrationFlowWorks() throws Exception {
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "Neha Gupta")
                        .param("email", "neha.gupta@campus.edu")
                        .param("studentId", "IT2025099")
                        .param("department", "Information Technology")
                        .param("semester", "Semester 4")
                        .param("phone", "+91 98700 11223")
                        .param("password", "Secret@123")
                        .param("confirmPassword", "Secret@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        User saved = userRepository.findByEmailIgnoreCase("neha.gupta@campus.edu").orElseThrow();
        assertThat(saved.getRole()).isEqualTo(Role.ROLE_STUDENT);
        assertThat(saved.getPassword()).startsWith("$2");
    }

    @Test
    @WithUserDetails("aarav.sharma@campus.edu")
    void studentCannotAccessAdminDashboard() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithUserDetails("aarav.sharma@campus.edu")
    void studentDashboardAndMatchesWork() throws Exception {
        mockMvc.perform(get("/dashboard")).andExpect(status().isOk());
        mockMvc.perform(get("/matches")).andExpect(status().isOk());
        mockMvc.perform(get("/claims/my-claims")).andExpect(status().isOk());
        mockMvc.perform(get("/notifications")).andExpect(status().isOk());
        mockMvc.perform(get("/profile")).andExpect(status().isOk());
    }

    @Test
    @WithUserDetails("admin@campus.edu")
    void adminPagesAccessibleToAdmin() throws Exception {
        mockMvc.perform(get("/admin/dashboard")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/students")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/items")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/claims")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/categories")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/notifications")).andExpect(status().isOk());
    }

    @Test
    void smartMatchingAndClaimLifecycleWorksEndToEnd() {
        User aarav = userRepository.findByEmailIgnoreCase("aarav.sharma@campus.edu").orElseThrow();
        User priya = userRepository.findByEmailIgnoreCase("priya.patel@campus.edu").orElseThrow();
        User admin = userRepository.findByEmailIgnoreCase("admin@campus.edu").orElseThrow();
        Category laptopCat = categoryRepository.findByNameIgnoreCase("Laptop").orElseThrow();

        ItemReportDto lostDto = new ItemReportDto();
        lostDto.setTitle("Silver MacBook Pro 14 Charger");
        lostDto.setCategoryId(laptopCat.getId());
        lostDto.setDescription("Apple 96W USB-C white charger with braided cable and blue tape mark.");
        lostDto.setItemDate(LocalDate.now().minusDays(1));
        lostDto.setLocation("Engineering Block C Lab");
        lostDto.setIdentifyingInfo("Blue electrical tape wrapped near adapter plug");
        Item lostItem = itemService.reportItem(ItemType.LOST, lostDto, null, aarav, "127.0.0.1");

        assertThat(lostItem.getReportCode()).startsWith("LST-");

        ItemReportDto foundDto = new ItemReportDto();
        foundDto.setTitle("Apple MacBook Pro USB-C Charger");
        foundDto.setCategoryId(laptopCat.getId());
        foundDto.setDescription("White Apple USB-C power adapter with braided cable found in Engineering Block C.");
        foundDto.setItemDate(LocalDate.now());
        foundDto.setLocation("Engineering Block C Lab 2");
        foundDto.setIdentifyingInfo("Has blue tape on adapter");

        MockMultipartFile sampleImg = new MockMultipartFile(
                "imageFile", "charger.png", "image/png", new byte[]{1, 2, 3, 4});
        Item foundItem = itemService.reportItem(ItemType.FOUND, foundDto, sampleImg, priya, "127.0.0.1");

        assertThat(foundItem.getReportCode()).startsWith("FND-");
        assertThat(foundItem.getImagePath()).startsWith("/uploads/");

        List<MatchResultDto> matches = matchingService.findMatchesForItem(lostItem);
        assertThat(matches).isNotEmpty();
        assertThat(matches.get(0).getMatchPercentage()).isGreaterThanOrEqualTo(60);

        // Submit claim by Aarav on Priya's found item
        ClaimRequestDto claimDto = new ClaimRequestDto();
        claimDto.setLostItemId(lostItem.getId());
        claimDto.setOwnershipExplanation("I left my MacBook charger in Engineering Block C yesterday evening.");
        claimDto.setIdentifyingDetails("There is blue electrical tape wrapped near the adapter plug.");
        Claim claim = claimService.submitClaim(foundItem.getId(), claimDto, aarav, "127.0.0.1");

        assertThat(claim.getClaimCode()).startsWith("CLM-");
        assertThat(itemService.getItemById(foundItem.getId()).getStatus()).isEqualTo(ItemStatus.CLAIM_PENDING);

        // Admin approves and marks returned
        claimService.reviewClaim(claim.getId(), ClaimStatus.APPROVED, "Verified tape mark", admin, "127.0.0.1");
        assertThat(itemService.getItemById(foundItem.getId()).getStatus()).isEqualTo(ItemStatus.CLAIMED);

        claimService.reviewClaim(claim.getId(), ClaimStatus.RETURNED, "Collected with ID", admin, "127.0.0.1");
        assertThat(itemService.getItemById(foundItem.getId()).getStatus()).isEqualTo(ItemStatus.RETURNED);
        assertThat(itemService.getItemById(lostItem.getId()).getStatus()).isEqualTo(ItemStatus.RETURNED);
        assertThat(notificationRepository.countByUserAndReadFalse(aarav)).isGreaterThanOrEqualTo(1);
    }

    @Test
    void searchAndFilterQueriesWorkAgainstDatabase() throws Exception {
        mockMvc.perform(get("/lost-items").param("keyword", "Wallet").param("sort", "newest"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Black Leather Bi-Fold Wallet")));

        mockMvc.perform(get("/found-items").param("keyword", "AirPods"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Apple AirPods Pro")));
    }
}
