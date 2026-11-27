package com.seochang.church;

import com.seochang.church.entity.User;
import com.seochang.church.repository.UserRepository;
import com.seochang.church.service.UserService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = SeochangChurchApplication.class, properties = {
        "spring.datasource.url=jdbc:h2:mem:pwchange;MODE=PostgreSQL;INIT=CREATE SCHEMA IF NOT EXISTS seochang_church_db",
        "spring.datasource.username=sa", "spring.datasource.password=", "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop", "spring.jpa.show-sql=false"
})
@AutoConfigureMockMvc
@Transactional
class PasswordChangeIntegrationTests {

    private static final String TOKEN = "pw-token";
    private static final String ORIGINAL = "original-pass-1";

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired UserService userService;
    @Autowired PasswordEncoder encoder;
    @Autowired EntityManager em;

    private User member(String username, String role) {
        User user = new User(username, encoder.encode(ORIGINAL), "홍길동", "바오로", null, role);
        user.setApproved(true);
        return users.saveAndFlush(user);
    }

    private MockHttpSession anonymousSession() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("csrfToken", TOKEN);
        return session;
    }

    /** 관리자가 비밀번호를 초기화하고, 회원이 임시 비밀번호로 로그인한 세션을 돌려준다. */
    private MockHttpSession loggedInWithTemporaryPassword(User user, String redirectUrl) throws Exception {
        String temporary = userService.resetPassword(user.getId());
        MockHttpSession session = anonymousSession();
        var request = post("/login").session(session).param("_csrf", TOKEN)
                .param("username", user.getUsername()).param("password", temporary);
        if (redirectUrl != null) request.param("redirectUrl", redirectUrl);
        mvc.perform(request).andExpect(status().is3xxRedirection());
        return session;
    }

    private User reload(User user) {
        em.flush();
        em.clear();
        return users.findById(user.getId()).orElseThrow();
    }

    @Test
    void adminResetMarksAccountAndLoginGoesStraightToChangePage() throws Exception {
        User user = member("member1", "USER");
        String temporary = userService.resetPassword(user.getId());
        assertThat(reload(user).isPasswordChangeRequired()).isTrue();

        mvc.perform(post("/login").session(anonymousSession()).param("_csrf", TOKEN)
                        .param("username", "member1").param("password", temporary)
                        .param("redirectUrl", "/bible"))
                .andExpect(redirectedUrl("/password/change?redirectUrl=%2Fbible"));
    }

    @Test
    void untilChangedEveryOtherPageLeadsBackToChangePage() throws Exception {
        MockHttpSession session = loggedInWithTemporaryPassword(member("member2", "USER"), null);

        mvc.perform(get("/password/change").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("새 비밀번호 설정")))
                .andExpect(content().string(containsString("홍길동 (바오로)")));
        mvc.perform(get("/").session(session)).andExpect(redirectedUrl("/password/change"));
        mvc.perform(get("/notices?category=notice").session(session))
                .andExpect(redirectedUrl("/password/change?redirectUrl=%2Fnotices%3Fcategory%3Dnotice"));
        mvc.perform(get("/profile").session(session)).andExpect(redirectedUrl("/password/change?redirectUrl=%2Fprofile"));
        mvc.perform(post("/profile").session(session).param("_csrf", TOKEN).param("name", "x").param("currentPassword", "x"))
                .andExpect(redirectedUrl("/password/change"));
        mvc.perform(get("/api/notifications/unread-count").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/logout").session(session).param("_csrf", TOKEN)).andExpect(redirectedUrl("/"));
    }

    @Test
    void adminWithTemporaryPasswordCannotOpenAdminPagesEither() throws Exception {
        MockHttpSession session = loggedInWithTemporaryPassword(member("admin1", "ADMIN"), null);
        mvc.perform(get("/admin").session(session)).andExpect(redirectedUrl("/password/change?redirectUrl=%2Fadmin"));
    }

    @Test
    void invalidNewPasswordsAreRejectedWithMessages() throws Exception {
        User user = member("member3", "USER");
        String temporary = userService.resetPassword(user.getId());
        MockHttpSession session = anonymousSession();
        mvc.perform(post("/login").session(session).param("_csrf", TOKEN)
                .param("username", "member3").param("password", temporary));

        mvc.perform(post("/password/change").session(session).param("_csrf", TOKEN)
                        .param("newPassword", "new-pass-123").param("confirmPassword", "new-pass-999"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("errorMessage", "새 비밀번호 확인이 일치하지 않습니다."));
        mvc.perform(post("/password/change").session(session).param("_csrf", TOKEN)
                        .param("newPassword", "short").param("confirmPassword", "short"))
                .andExpect(model().attribute("errorMessage", "새 비밀번호는 8자 이상, UTF-8 기준 72바이트 이하여야 합니다."));
        mvc.perform(post("/password/change").session(session).param("_csrf", TOKEN)
                        .param("newPassword", temporary).param("confirmPassword", temporary))
                .andExpect(model().attribute("errorMessage", "임시 비밀번호와 다른 새 비밀번호를 입력해주세요."));

        assertThat(reload(user).isPasswordChangeRequired()).isTrue();
    }

    @Test
    void changingPasswordUnlocksSiteAndReturnsToOriginalPage() throws Exception {
        User user = member("member4", "USER");
        String temporary = userService.resetPassword(user.getId());
        MockHttpSession session = anonymousSession();
        mvc.perform(post("/login").session(session).param("_csrf", TOKEN)
                .param("username", "member4").param("password", temporary).param("redirectUrl", "/bible"));

        mvc.perform(post("/password/change").session(session).param("_csrf", TOKEN)
                        .param("newPassword", "brand-new-pass").param("confirmPassword", "brand-new-pass")
                        .param("redirectUrl", "/bible"))
                .andExpect(redirectedUrl("/bible"))
                .andExpect(flash().attribute("passwordChanged", true));

        User saved = reload(user);
        assertThat(saved.isPasswordChangeRequired()).isFalse();
        assertThat(encoder.matches("brand-new-pass", saved.getPassword())).isTrue();
        assertThat(encoder.matches(temporary, saved.getPassword())).isFalse();
        mvc.perform(get("/").session(session)).andExpect(status().isOk());

        // 다음 로그인부터는 새 비밀번호로 바로 들어간다.
        mvc.perform(post("/login").session(anonymousSession()).param("_csrf", TOKEN)
                        .param("username", "member4").param("password", "brand-new-pass"))
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void openRedirectTargetsAreIgnoredAfterChange() throws Exception {
        MockHttpSession session = loggedInWithTemporaryPassword(member("member5", "USER"), null);
        mvc.perform(post("/password/change").session(session).param("_csrf", TOKEN)
                        .param("newPassword", "brand-new-pass").param("confirmPassword", "brand-new-pass")
                        .param("redirectUrl", "//evil.example.com"))
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void membersWithoutResetAreSentToTheirNormalProfilePage() throws Exception {
        User user = member("member6", "USER");
        MockHttpSession session = anonymousSession();
        mvc.perform(post("/login").session(session).param("_csrf", TOKEN)
                        .param("username", "member6").param("password", ORIGINAL))
                .andExpect(redirectedUrl("/"));
        mvc.perform(get("/password/change").session(session)).andExpect(redirectedUrl("/profile"));
        mvc.perform(post("/password/change").session(session).param("_csrf", TOKEN)
                        .param("newPassword", "brand-new-pass").param("confirmPassword", "brand-new-pass"))
                .andExpect(redirectedUrl("/profile"));
        assertThat(encoder.matches(ORIGINAL, reload(user).getPassword())).isTrue();
    }

    @Test
    void anonymousVisitorIsSentToLogin() throws Exception {
        mvc.perform(get("/password/change")).andExpect(redirectedUrl("/login"));
    }

    @Test
    void changingPasswordFromProfileAlsoClearsTheFlag() {
        User user = member("member7", "USER");
        String temporary = userService.resetPassword(user.getId());
        userService.updateProfile(user.getId(), "홍길동", "바오로", "", "", temporary, "profile-new-pass", "profile-new-pass");
        assertThat(reload(user).isPasswordChangeRequired()).isFalse();
    }
}
