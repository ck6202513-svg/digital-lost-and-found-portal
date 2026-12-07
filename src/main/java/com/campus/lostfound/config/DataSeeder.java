package com.campus.lostfound.config;

import com.campus.lostfound.entity.*;
import com.campus.lostfound.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class DataSeeder implements CommandLineRunner {

    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final AdminProfileRepository adminProfileRepository;
    private final ItemRepository itemRepository;
    private final ClaimRepository claimRepository;
    private final NotificationRepository notificationRepository;
    private final ActivityLogRepository activityLogRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    @Value("${app.security.admin-seed-email:admin@campus.edu}")
    private String adminEmail;

    @Value("${app.security.admin-seed-password:Admin@123}")
    private String adminPassword;

    @Value("${app.security.student-seed-email:aarav.sharma@campus.edu}")
    private String studentEmail;

    @Value("${app.security.student-seed-password:Student@123}")
    private String studentPassword;

    public DataSeeder(CategoryRepository categoryRepository,
                      UserRepository userRepository,
                      AdminProfileRepository adminProfileRepository,
                      ItemRepository itemRepository,
                      ClaimRepository claimRepository,
                      NotificationRepository notificationRepository,
                      ActivityLogRepository activityLogRepository,
                      PasswordEncoder passwordEncoder) {
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.adminProfileRepository = adminProfileRepository;
        this.itemRepository = itemRepository;
        this.claimRepository = claimRepository;
        this.notificationRepository = notificationRepository;
        this.activityLogRepository = activityLogRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedEnabled) {
            return;
        }
        seedCategories();
        if (userRepository.count() == 0) {
            seedUsersAndSampleData();
        }
    }

    private void seedCategories() {
        List<CategorySpec> specs = List.of(
                new CategorySpec("ID Card", "id-card", "bi-person-badge-fill", "Student ID cards, library passes, and lab access badges", "#06b6d4", "/images/items/id-card.svg", 1),
                new CategorySpec("Mobile Phone", "mobile-phone", "bi-phone-fill", "Smartphones, feature phones, and protective cases", "#3b82f6", "/images/items/mobile-phone.svg", 2),
                new CategorySpec("Laptop", "laptop", "bi-laptop-fill", "Laptops, tablets, chargers, and sleeves", "#8b5cf6", "/images/items/laptop.svg", 3),
                new CategorySpec("Books", "books", "bi-book-half", "Textbooks, lab manuals, notebooks, and planners", "#22d3ee", "/images/items/books.svg", 4),
                new CategorySpec("Wallet", "wallet", "bi-wallet2", "Leather wallets, cardholders, and coin pouches", "#6366f1", "/images/items/wallet.svg", 5),
                new CategorySpec("Keys", "keys", "bi-key-fill", "Hostel keys, bike keys, keychains, and fobs", "#0ea5e9", "/images/items/keys.svg", 6),
                new CategorySpec("Earphones", "earphones", "bi-earbuds", "Wireless earbuds, AirPods, and headphones", "#a855f7", "/images/items/earphones.svg", 7),
                new CategorySpec("Bags", "bags", "bi-backpack2-fill", "Backpacks, messenger bags, and laptop totes", "#2563eb", "/images/items/bags.svg", 8),
                new CategorySpec("Watches", "watches", "bi-smartwatch", "Smartwatches, fitness bands, and analog watches", "#14b8a6", "/images/items/watches.svg", 9),
                new CategorySpec("Documents", "documents", "bi-file-earmark-text-fill", "Certificates, admit cards, folders, and transcripts", "#38bdf8", "/images/items/documents.svg", 10),
                new CategorySpec("Other Items", "other-items", "bi-box-seam-fill", "Calculators, water bottles, umbrellas, and accessories", "#94a3b8", "/images/items/other-items.svg", 11)
        );

        for (CategorySpec spec : specs) {
            if (categoryRepository.findByNameIgnoreCase(spec.name()).isEmpty()) {
                Category c = new Category();
                c.setName(spec.name());
                c.setSlug(spec.slug());
                c.setIconClass(spec.iconClass());
                c.setDescription(spec.description());
                c.setColorAccent(spec.color());
                c.setDefaultImage(spec.defaultImage());
                c.setActive(true);
                c.setDisplayOrder(spec.order());
                categoryRepository.save(c);
            }
        }
    }

    private void seedUsersAndSampleData() {
        User adminUser = createUser(
                "Dr. Meera Kulkarni",
                adminEmail,
                "ADM-001",
                "Student Affairs & Campus Security",
                "Staff",
                "+91 98201 44010",
                adminPassword,
                Role.ROLE_ADMIN,
                "#a855f7"
        );

        AdminProfile adminProfile = new AdminProfile();
        adminProfile.setUser(adminUser);
        adminProfile.setEmployeeCode("EMP-CF-2026-01");
        adminProfile.setDesignation("Chief Campus Lost & Found Officer");
        adminProfile.setOfficeLocation("Student Union Block, Room 104");
        adminProfile.setAccessLevel("SUPER_ADMIN");
        adminProfileRepository.save(adminProfile);

        User aarav = createUser(
                "Aarav Sharma",
                studentEmail,
                "CS2024042",
                "Computer Science & Engineering",
                "Semester 5",
                "+91 98765 43210",
                studentPassword,
                Role.ROLE_STUDENT,
                "#06b6d4"
        );

        User priya = createUser(
                "Priya Patel",
                "priya.patel@campus.edu",
                "EC2024118",
                "Electronics & Communication",
                "Semester 3",
                "+91 98112 55432",
                studentPassword,
                Role.ROLE_STUDENT,
                "#3b82f6"
        );

        User rohan = createUser(
                "Rohan Verma",
                "rohan.verma@campus.edu",
                "ME2023077",
                "Mechanical Engineering",
                "Semester 7",
                "+91 97654 22109",
                studentPassword,
                Role.ROLE_STUDENT,
                "#8b5cf6"
        );

        Map<String, Category> cats = categoryRepository.findAll().stream()
                .collect(Collectors.toMap(Category::getName, c -> c));

        LocalDate today = LocalDate.now();

        // Lost Items
        Item lostWallet = createItem("LST-2026-1001", ItemType.LOST, "Black Leather Bi-Fold Wallet",
                cats.get("Wallet"),
                "Slim black matte leather wallet containing metro card and cafeteria smart card. Slightly worn corner on top right.",
                today.minusDays(2), "Central Library - 2nd Floor Reading Hall",
                "/images/items/wallet.svg", "Has initials 'A.S.' embossed inside the inner pocket", aarav.getEmail(),
                ItemStatus.POTENTIAL_MATCH, ApprovalStatus.APPROVED, aarav);

        Item lostPhone = createItem("LST-2026-1002", ItemType.LOST, "iPhone 15 Pro - Titanium Blue",
                cats.get("Mobile Phone"),
                "iPhone 15 Pro in a translucent MagSafe case with a small university robotics sticker on the back.",
                today.minusDays(3), "Main Auditorium - Row G",
                "/images/items/mobile-phone.svg", "Lockscreen wallpaper is a dark nebula photo; IMEI ending in 8842", priya.getEmail(),
                ItemStatus.LOST, ApprovalStatus.APPROVED, priya);

        Item lostBook = createItem("LST-2026-1003", ItemType.LOST, "Introduction to Algorithms (CLRS 4th Ed)",
                cats.get("Books"),
                "Hardcover blue and white textbook with yellow sticky notes marking chapters 15 and 22.",
                today.minusDays(5), "Engineering Block B - Lecture Hall 204",
                "/images/items/books.svg", "Name 'Aarav S.' written on page 3 top corner", aarav.getEmail(),
                ItemStatus.LOST, ApprovalStatus.APPROVED, aarav);

        Item lostId = createItem("LST-2026-1004", ItemType.LOST, "Campus Student ID Card & Lanyard",
                cats.get("ID Card"),
                "Blue university lanyard with laminated student ID card and NFC library access badge.",
                today.minusDays(1), "Innovation Cafeteria - Outdoor Seating",
                "/images/items/id-card.svg", "Student ID EC2024118 printed below barcode", priya.getEmail(),
                ItemStatus.POTENTIAL_MATCH, ApprovalStatus.APPROVED, priya);

        Item lostWatch = createItem("LST-2026-1005", ItemType.LOST, "Samsung Galaxy Watch 6 Classic",
                cats.get("Watches"),
                "Black stainless steel smartwatch with dark navy silicone strap.",
                today.minusDays(9), "Sports Complex - Indoor Badminton Court",
                "/images/items/watches.svg", "Small scratch near rotating bezel at 4 o'clock", rohan.getEmail(),
                ItemStatus.RETURNED, ApprovalStatus.APPROVED, rohan);

        // Found Items
        Item foundWallet = createItem("FND-2026-2001", ItemType.FOUND, "Black Leather Wallet with Metro Card",
                cats.get("Wallet"),
                "Found a black leather bi-fold wallet near the Central Library study desks on the second floor.",
                today.minusDays(1), "Central Library - 2nd Floor Study Desk",
                "/images/items/wallet.svg", "Kept safe with library security desk; initials visible inside", priya.getEmail(),
                ItemStatus.CLAIM_PENDING, ApprovalStatus.APPROVED, priya);

        Item foundId = createItem("FND-2026-2002", ItemType.FOUND, "Student ID Card on Blue Campus Lanyard",
                cats.get("ID Card"),
                "Found a student ID card attached to a navy lanyard near the Innovation Cafeteria coffee counter.",
                today, "Innovation Cafeteria - Coffee Counter",
                "/images/items/id-card.svg", "Handed over to Student Affairs Lost & Found Desk", rohan.getEmail(),
                ItemStatus.FOUND, ApprovalStatus.APPROVED, rohan);

        Item foundEarphones = createItem("FND-2026-2003", ItemType.FOUND, "Apple AirPods Pro (2nd Gen) in Navy Case",
                cats.get("Earphones"),
                "White AirPods Pro charging case inside a protective dark navy silicone cover with carabiner clip.",
                today.minusDays(2), "Computer Science Lab 3 - Workstation 14",
                "/images/items/earphones.svg", "Case has subtle geometric pattern on front", aarav.getEmail(),
                ItemStatus.FOUND, ApprovalStatus.APPROVED, aarav);

        Item foundKeys = createItem("FND-2026-2004", ItemType.FOUND, "Hostel Room Keychain with 3 Brass Keys",
                cats.get("Keys"),
                "Keyring holding 3 brass keys and a metallic rocket keychain tag found near the parking bay.",
                today.minusDays(4), "North Hostel Gate - Bicycle Parking",
                "/images/items/keys.svg", "Tag has room number engraved on reverse side", priya.getEmail(),
                ItemStatus.FOUND, ApprovalStatus.APPROVED, priya);

        Item foundBag = createItem("FND-2026-2005", ItemType.FOUND, "Charcoal Waterproof Laptop Backpack",
                cats.get("Bags"),
                "15-inch minimalist charcoal backpack left beside the Auditorium stairs after seminar.",
                today.minusDays(3), "Main Auditorium - East Staircase",
                "/images/items/bags.svg", "Contains USB-C adapter and graph notebook inside", rohan.getEmail(),
                ItemStatus.FOUND, ApprovalStatus.APPROVED, rohan);

        Item foundWatch = createItem("FND-2026-2006", ItemType.FOUND, "Black Smartwatch (Galaxy Watch)",
                cats.get("Watches"),
                "Black smartwatch found inside locker bench #12 at the Sports Complex.",
                today.minusDays(8), "Sports Complex - Locker Room",
                "/images/items/watches.svg", "Returned after serial verification", aarav.getEmail(),
                ItemStatus.RETURNED, ApprovalStatus.APPROVED, aarav);

        // One pending approval report so admin moderation queue is populated immediately
        createItem("FND-2026-2007", ItemType.FOUND, "Casio fx-991EX Scientific Calculator",
                cats.get("Other Items"),
                "Black & white scientific calculator left on exam desk #28 after afternoon quiz.",
                today, "Academic Block A - Room 108",
                "/images/items/other-items.svg", "Small label on back cover", rohan.getEmail(),
                ItemStatus.FOUND, ApprovalStatus.PENDING, rohan);

        // Sample Claims
        Claim pendingClaim = new Claim();
        pendingClaim.setClaimCode("CLM-2026-5001");
        pendingClaim.setItem(foundWallet);
        pendingClaim.setClaimant(aarav);
        pendingClaim.setLostItem(lostWallet);
        pendingClaim.setOwnershipExplanation("I lost this exact black leather wallet while studying on the 2nd floor of Central Library two days ago.");
        pendingClaim.setIdentifyingDetails("The inside pocket has gold-foil embossed initials 'A.S.' and contains my campus cafeteria card.");
        pendingClaim.setStatus(ClaimStatus.PENDING);
        claimRepository.save(pendingClaim);

        Claim returnedClaim = new Claim();
        returnedClaim.setClaimCode("CLM-2026-5002");
        returnedClaim.setItem(foundWatch);
        returnedClaim.setClaimant(rohan);
        returnedClaim.setLostItem(lostWatch);
        returnedClaim.setOwnershipExplanation("My Galaxy Watch 6 Classic fell off near the badminton court locker bench.");
        returnedClaim.setIdentifyingDetails("Paired with my phone Bluetooth ID and has a minor bezel scratch near 4 o'clock.");
        returnedClaim.setStatus(ClaimStatus.RETURNED);
        returnedClaim.setAdminNotes("Verified via Bluetooth pairing in person at Student Union Room 104.");
        returnedClaim.setReviewedBy(adminUser);
        returnedClaim.setReviewedAt(LocalDateTime.now().minusDays(6));
        claimRepository.save(returnedClaim);

        // Sample Notifications
        createNotification(aarav,
                "Potential Match Discovered (91%)",
                "Found item 'Black Leather Wallet with Metro Card' (FND-2026-2001) closely matches your lost report 'Black Leather Bi-Fold Wallet'.",
                NotificationType.MATCH,
                "/found-items/" + foundWallet.getId(),
                false);

        createNotification(aarav,
                "Claim Request Submitted (CLM-2026-5001)",
                "Your ownership claim for 'Black Leather Wallet with Metro Card' is pending verification by campus administration.",
                NotificationType.SYSTEM,
                "/claims/my-claims",
                false);

        createNotification(priya,
                "Potential Match Found (88%)",
                "A newly found Student ID Card on Blue Campus Lanyard (FND-2026-2002) near Innovation Cafeteria may be yours!",
                NotificationType.MATCH,
                "/found-items/" + foundId.getId(),
                false);

        createNotification(rohan,
                "Item Successfully Returned",
                "Your claim CLM-2026-5002 for Samsung Galaxy Watch 6 Classic has been marked as Returned.",
                NotificationType.CLAIM_APPROVED,
                "/claims/my-claims",
                true);

        createNotification(adminUser,
                "1 Pending Report & 1 Pending Claim",
                "You have 1 newly submitted item report awaiting moderation and 1 ownership claim ready for review.",
                NotificationType.ADMIN_ALERT,
                "/admin/claims",
                false);

        // Sample Activity Logs
        createActivity(aarav, "REPORT_LOST", "ITEM", lostWallet.getId(), "Aarav Sharma reported lost item: Black Leather Bi-Fold Wallet (LST-2026-1001)");
        createActivity(priya, "REPORT_FOUND", "ITEM", foundWallet.getId(), "Priya Patel registered found item: Black Leather Wallet with Metro Card (FND-2026-2001)");
        createActivity(aarav, "CLAIM_SUBMIT", "CLAIM", pendingClaim.getId(), "Aarav Sharma submitted claim CLM-2026-5001 for FND-2026-2001");
        createActivity(adminUser, "ADMIN_CLAIM_RETURNED", "CLAIM", returnedClaim.getId(), "Dr. Meera Kulkarni verified and returned watch claim CLM-2026-5002");
        createActivity(rohan, "REPORT_FOUND", "ITEM", foundId.getId(), "Rohan Verma registered found item: Student ID Card on Blue Campus Lanyard (FND-2026-2002)");
    }

    private User createUser(String fullName, String email, String studentId, String dept,
                            String semester, String phone, String rawPassword, Role role, String accent) {
        User u = new User();
        u.setFullName(fullName);
        u.setEmail(email);
        u.setStudentId(studentId);
        u.setDepartment(dept);
        u.setSemester(semester);
        u.setPhone(phone);
        u.setPassword(passwordEncoder.encode(rawPassword));
        u.setRole(role);
        u.setEnabled(true);
        u.setAvatarAccent(accent);
        return userRepository.save(u);
    }

    private Item createItem(String code, ItemType type, String title, Category category, String desc,
                            LocalDate date, String location, String imagePath, String identifyingInfo,
                            String contactInfo, ItemStatus status, ApprovalStatus approvalStatus, User reporter) {
        Item item = new Item();
        item.setReportCode(code);
        item.setItemType(type);
        item.setTitle(title);
        item.setCategory(category);
        item.setDescription(desc);
        item.setItemDate(date);
        item.setLocation(location);
        item.setImagePath(imagePath);
        item.setIdentifyingInfo(identifyingInfo);
        item.setContactInfo(contactInfo);
        item.setStatus(status);
        item.setApprovalStatus(approvalStatus);
        item.setReporter(reporter);
        return itemRepository.save(item);
    }

    private void createNotification(User user, String title, String message, NotificationType type, String url, boolean read) {
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(title);
        n.setMessage(message);
        n.setType(type);
        n.setRelatedUrl(url);
        n.setRead(read);
        notificationRepository.save(n);
    }

    private void createActivity(User user, String actionType, String entityType, Long entityId, String desc) {
        ActivityLog log = new ActivityLog();
        log.setUser(user);
        log.setActionType(actionType);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDescription(desc);
        log.setIpAddress("127.0.0.1");
        activityLogRepository.save(log);
    }

    private record CategorySpec(String name, String slug, String iconClass, String description,
                                String color, String defaultImage, int order) {}
}
