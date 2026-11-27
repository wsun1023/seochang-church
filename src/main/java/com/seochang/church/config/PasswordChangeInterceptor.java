package com.seochang.church.config;

import com.seochang.church.entity.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * 비밀번호가 초기화된 회원(임시 비밀번호로 로그인)은 새 비밀번호를 정할 때까지
 * 비밀번호 변경 화면과 로그아웃만 쓸 수 있게 한다.
 * SessionRefreshInterceptor 뒤에 등록해서 세션의 회원 정보가 DB 기준 최신 상태일 때 검사한다.
 */
@Component
public class PasswordChangeInterceptor implements HandlerInterceptor {

    public static final String CHANGE_PATH = "/password/change";
    private static final Set<String> ALLOWED_PATHS = Set.of(CHANGE_PATH, "/logout", "/error");

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod)) return true; // 정적 파일(css, js, 이미지)은 통과
        HttpSession session = request.getSession(false);
        if (session == null || !(session.getAttribute("loginUser") instanceof User user) || !user.isPasswordChangeRequired()) {
            return true;
        }
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (ALLOWED_PATHS.contains(path)) return true;

        if (path.startsWith("/api/")) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "비밀번호를 먼저 변경해주세요.");
        } else if ("GET".equalsIgnoreCase(request.getMethod())) {
            String target = path + (request.getQueryString() != null ? "?" + request.getQueryString() : "");
            String query = "/".equals(target) ? "" : "?redirectUrl=" + URLEncoder.encode(target, StandardCharsets.UTF_8);
            response.sendRedirect(request.getContextPath() + CHANGE_PATH + query);
        } else {
            response.sendRedirect(request.getContextPath() + CHANGE_PATH);
        }
        return false;
    }
}
