package com.Portfolio.OBBangDo.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class LoginCheckFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String path = request.getRequestURI().substring(request.getContextPath().length());

        // 열어 둘 경로 (관리자 로그인 포함)
        if (path.equals("/admin/login") || path.equals("/api/admin/login")) {
            chain.doFilter(request, response);
            return;
        }

        // [A 합치기] A의 등록·수정·삭제 API(GET 말고 전부)는 관리자만. 목록 조회(GET)는 누구나 볼 수 있게 둠
        boolean aWrite = !"GET".equals(request.getMethod())
                && (path.startsWith("/api/products") || path.startsWith("/api/bakeries")
                    || path.startsWith("/api/categories") || path.startsWith("/api/rounds"));

        boolean admin = path.startsWith("/api/admin") || aWrite;
        boolean user = path.startsWith("/api/me");

        if (!admin && !user) {          // 보호 대상이 아니면 통과
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = request.getSession(false);
        Object userId = session == null ? null : session.getAttribute("LOGIN_USER_ID");
        Object role = session == null ? null : session.getAttribute("LOGIN_USER_ROLE");

        if (userId == null) {           // 비로그인
            deny(request, response, 401, "AUTH_REQUIRED", "로그인이 필요합니다");
            return;
        }
        if (admin && !"ADMIN".equals(role)) {   // 일반 회원이 관리자 경로 접근
            deny(request, response, 403, "FORBIDDEN", "권한이 없습니다");
            return;
        }
        chain.doFilter(request, response);
    }

    private void deny(HttpServletRequest req, HttpServletResponse res,
                      int status, String code, String msg) throws IOException {
        boolean api = req.getRequestURI().startsWith("/api");
        if (!api && status == 401) {    // 화면 요청은 로그인 페이지로
            res.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"code\":\"" + code + "\",\"message\":\"" + msg + "\",\"fieldErrors\":{}}");
    }
}