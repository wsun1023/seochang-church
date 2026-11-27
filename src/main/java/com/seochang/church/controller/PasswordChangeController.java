package com.seochang.church.controller;

import com.seochang.church.config.PasswordChangeInterceptor;
import com.seochang.church.entity.User;
import com.seochang.church.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** 관리자가 비밀번호를 초기화한 회원이 첫 로그인 직후 새 비밀번호를 정하는 화면. */
@Controller
public class PasswordChangeController {

    private final UserService userService;

    public PasswordChangeController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping(PasswordChangeInterceptor.CHANGE_PATH)
    public String form(@RequestParam(value = "redirectUrl", required = false) String redirectUrl,
                       HttpSession session, Model model) {
        User user = (User) session.getAttribute("loginUser");
        if (user == null) return "redirect:/login";
        if (!user.isPasswordChangeRequired()) return "redirect:" + profilePath(user);
        model.addAttribute("redirectUrl", AuthController.sanitizeRedirectUrl(redirectUrl));
        model.addAttribute("displayName", user.getDisplayName());
        return "password_change";
    }

    @PostMapping(PasswordChangeInterceptor.CHANGE_PATH)
    public String change(@RequestParam(value = "newPassword", defaultValue = "") String newPassword,
                         @RequestParam(value = "confirmPassword", defaultValue = "") String confirmPassword,
                         @RequestParam(value = "redirectUrl", required = false) String redirectUrl,
                         HttpSession session, Model model, RedirectAttributes redirect) {
        User user = (User) session.getAttribute("loginUser");
        if (user == null) return "redirect:/login";
        String target = AuthController.sanitizeRedirectUrl(redirectUrl);
        try {
            User updated = userService.changeRequiredPassword(user.getId(), newPassword, confirmPassword);
            session.setAttribute("loginUser", updated);
            redirect.addFlashAttribute("passwordChanged", true);
            return "redirect:" + (target != null ? target : "/");
        } catch (IllegalStateException alreadyChanged) {
            return "redirect:" + profilePath(user);
        } catch (IllegalArgumentException error) {
            model.addAttribute("errorMessage", error.getMessage());
            model.addAttribute("redirectUrl", target);
            model.addAttribute("displayName", user.getDisplayName());
            return "password_change";
        }
    }

    private static String profilePath(User user) {
        return "ADMIN".equals(user.getRole()) ? "/admin/profile" : "/profile";
    }
}
