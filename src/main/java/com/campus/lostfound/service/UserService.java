package com.campus.lostfound.service;

import com.campus.lostfound.dto.PasswordChangeDto;
import com.campus.lostfound.dto.ProfileUpdateDto;
import com.campus.lostfound.dto.RegistrationDto;
import com.campus.lostfound.entity.NotificationType;
import com.campus.lostfound.entity.Role;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.exception.BadRequestException;
import com.campus.lostfound.exception.ResourceNotFoundException;
import com.campus.lostfound.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;

    public UserService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       NotificationService notificationService,
                       ActivityLogService activityLogService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
    }

    @Transactional
    public User registerStudent(RegistrationDto dto, String ipAddress) {
        String email = dto.getEmail().trim().toLowerCase();
        String studentId = dto.getStudentId().trim().toUpperCase();

        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new BadRequestException("Password and confirm password do not match.");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BadRequestException("An account with this college email already exists.");
        }
        if (userRepository.existsByStudentIdIgnoreCase(studentId)) {
            throw new BadRequestException("This Student ID is already registered.");
        }

        User user = new User();
        user.setFullName(dto.getFullName().trim());
        user.setEmail(email);
        user.setStudentId(studentId);
        user.setDepartment(dto.getDepartment().trim());
        user.setSemester(dto.getSemester().trim());
        user.setPhone(dto.getPhone().trim());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRole(Role.ROLE_STUDENT);
        user.setEnabled(true);
        user.setAvatarAccent("#06b6d4");

        User saved = userRepository.save(user);
        notificationService.notifyUser(
                saved,
                "Welcome to Campus Digital Lost & Found",
                "Your student account (" + saved.getStudentId() + ") is active. You can now report lost/found belongings and track smart matches.",
                NotificationType.SYSTEM,
                "/dashboard"
        );
        activityLogService.log(saved, "USER_REGISTER", "USER", saved.getId(),
                "New student registered: " + saved.getFullName() + " (" + saved.getStudentId() + ")", ipAddress);
        return saved;
    }

    @Transactional(readOnly = true)
    public User getById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + id));
    }

    @Transactional(readOnly = true)
    public User getByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }

    @Transactional
    public User updateProfile(User user, ProfileUpdateDto dto, String ipAddress) {
        user.setFullName(dto.getFullName().trim());
        user.setDepartment(dto.getDepartment().trim());
        user.setSemester(dto.getSemester().trim());
        user.setPhone(dto.getPhone().trim());
        User saved = userRepository.save(user);
        activityLogService.log(saved, "PROFILE_UPDATE", "USER", saved.getId(),
                saved.getFullName() + " updated profile information", ipAddress);
        return saved;
    }

    @Transactional
    public void changePassword(User user, PasswordChangeDto dto, String ipAddress) {
        if (!passwordEncoder.matches(dto.getCurrentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect.");
        }
        if (!dto.getNewPassword().equals(dto.getConfirmPassword())) {
            throw new BadRequestException("New password and confirmation do not match.");
        }
        user.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        userRepository.save(user);
        activityLogService.log(user, "PASSWORD_CHANGE", "USER", user.getId(),
                user.getFullName() + " changed account password", ipAddress);
    }

    @Transactional
    public String initiatePasswordReset(String email) {
        User user = userRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new ResourceNotFoundException("No account found with email: " + email));
        String token = UUID.randomUUID().toString();
        user.setResetToken(token);
        user.setResetTokenExpiry(LocalDateTime.now().plusHours(1));
        userRepository.save(user);
        activityLogService.log(user, "PASSWORD_RESET_REQUEST", "USER", user.getId(),
                "Password reset token generated for " + user.getEmail(), null);
        return token;
    }

    @Transactional
    public void resetPasswordWithToken(String token, String newPassword, String confirmPassword) {
        if (!newPassword.equals(confirmPassword)) {
            throw new BadRequestException("New password and confirm password do not match.");
        }
        if (newPassword.length() < 6) {
            throw new BadRequestException("Password must be at least 6 characters long.");
        }
        User user = userRepository.findByResetToken(token)
                .orElseThrow(() -> new BadRequestException("Invalid or expired password reset link."));
        if (user.getResetTokenExpiry() == null || user.getResetTokenExpiry().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("This password reset link has expired. Please request a new one.");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setResetToken(null);
        user.setResetTokenExpiry(null);
        userRepository.save(user);
        activityLogService.log(user, "PASSWORD_RESET_COMPLETE", "USER", user.getId(),
                "Password successfully reset for " + user.getEmail(), null);
    }

    @Transactional(readOnly = true)
    public Page<User> searchStudents(String keyword, int page, int size) {
        return userRepository.searchStudents(Role.ROLE_STUDENT, keyword, PageRequest.of(page, size));
    }

    @Transactional
    public User toggleStudentStatus(Long studentId, User admin, String ipAddress) {
        User student = getById(studentId);
        if (student.getRole() == Role.ROLE_ADMIN) {
            throw new BadRequestException("Administrator accounts cannot be disabled here.");
        }
        student.setEnabled(!student.isEnabled());
        User saved = userRepository.save(student);
        activityLogService.log(admin, "ADMIN_TOGGLE_USER", "USER", saved.getId(),
                "Admin " + (saved.isEnabled() ? "enabled" : "suspended") + " student account " + saved.getEmail(), ipAddress);
        return saved;
    }

    @Transactional(readOnly = true)
    public long countTotalStudents() {
        return userRepository.countByRole(Role.ROLE_STUDENT);
    }
}
