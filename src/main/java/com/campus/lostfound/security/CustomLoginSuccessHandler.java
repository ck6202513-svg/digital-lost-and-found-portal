package com.campus.lostfound.security;

import com.campus.lostfound.entity.Role;
import com.campus.lostfound.repository.UserRepository;
import com.campus.lostfound.service.ActivityLogService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class CustomLoginSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private final UserRepository userRepository;
    private final ActivityLogService activityLogService;

    public CustomLoginSuccessHandler(UserRepository userRepository, ActivityLogService activityLogService) {
        this.userRepository = userRepository;
        this.activityLogService = activityLogService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws ServletException, IOException {
        if (authentication.getPrincipal() instanceof CustomUserDetails principal) {
            userRepository.findById(principal.getId()).ifPresent(user ->
                    activityLogService.log(user, "USER_LOGIN", "USER", user.getId(),
                            user.getFullName() + " signed in to the portal", request.getRemoteAddr())
            );
            if (principal.getRole() == Role.ROLE_ADMIN) {
                getRedirectStrategy().sendRedirect(request, response, "/admin/dashboard");
                return;
            }
            setDefaultTargetUrl("/dashboard");
        }
        super.onAuthenticationSuccess(request, response, authentication);
    }
}
