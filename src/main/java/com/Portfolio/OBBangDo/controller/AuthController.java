package com.Portfolio.OBBangDo.controller;

import com.Portfolio.OBBangDo.dto.LoginRequest;
import com.Portfolio.OBBangDo.dto.MeResponse;
import com.Portfolio.OBBangDo.dto.SignupRequest;
import com.Portfolio.OBBangDo.dto.UpdateMeRequest;
import com.Portfolio.OBBangDo.entity.User;
import com.Portfolio.OBBangDo.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class AuthController {
    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/api/signup") // 회원가입
    public ResponseEntity<Void> signup(@Valid @RequestBody SignupRequest req) {
        userService.signup(req.email(), req.password(), req.name(), req.phone());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/api/login") // 로그인
    public ResponseEntity<Void> login(@Valid @RequestBody LoginRequest req, HttpServletRequest request){
        User user = userService.login(req.email(), req.password());
        HttpSession session = request.getSession();
        session.setAttribute("LOGIN_USER_ID", user.getId());
        session.setAttribute("LOGIN_USER_ROLE", user.getRole());
        session.setAttribute("loginUserId", user.getId()); // C·D 코드가 읽는 이름 (Long)
        return ResponseEntity.ok().build();
    }

    @PostMapping("/api/logout") // 로그아웃
    public ResponseEntity<Void> logout(HttpSession session) {
        session.invalidate();
        return ResponseEntity.ok().build();
    }

    @GetMapping("/api/me")
    public MeResponse me(HttpSession session) {
        Long userId = (Long) session.getAttribute("LOGIN_USER_ID");
        User u = userService.findById(userId);
        return new MeResponse(u.getName(), u.getEmail(), u.getPhone(),
                u.isNotifyEnabled(), u.getPointBalance(), u.getRole());
    }

    @PatchMapping("/api/me")
    public MeResponse updateMe(@Valid @RequestBody UpdateMeRequest req, HttpSession session) {
        Long userId = (Long) session.getAttribute("LOGIN_USER_ID");
        User u = userService.updateMe(userId, req.phone(), req.notifyEnabled());
        return new MeResponse(u.getName(), u.getEmail(), u.getPhone(),
                u.isNotifyEnabled(), u.getPointBalance(), u.getRole());
    }
}