package com.Portfolio.OBBangDo.service;

import com.Portfolio.OBBangDo.dto.AdminMemberResponse;
import com.Portfolio.OBBangDo.entity.User;
import com.Portfolio.OBBangDo.exception.ApiException;
import com.Portfolio.OBBangDo.repository.UserRepository;
import com.project.bbang.service.partC.CartService;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CartService cartService; // C파트 장바구니

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, CartService cartService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.cartService = cartService;
    }

    @Transactional // 회원 저장 + 장바구니 생성을 한 묶음으로 (하나라도 실패하면 둘 다 취소)
    public void signup(String email, String rawPassword, String name, String phone) {
        if (userRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_DUPLICATED", "이미 가입된 이메일입니다");
        }
        User user = new User(email, passwordEncoder.encode(rawPassword), name, phone);
        userRepository.save(user);
        cartService.createCart(user.getId()); // 가입하면 장바구니 1개 만들어 주기
    }

    public User login(String email, String rawPassword) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED, "LOGIN_FAILED", "이메일 또는 비밀번호가 올바르지 않습니다"));
        if (!passwordEncoder.matches(rawPassword, user.getPassword())) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED, "LOGIN_FAILED", "이메일 또는 비밀번호가 올바르지 않습니다");
        }
        return user;
    }

    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "회원을 찾을 수 없습니다"));
    }

    public List<AdminMemberResponse> findAllMembers() {
        return userRepository.findAll(Sort.by(Sort.Direction.DESC, "id"))
                .stream()
                .map(AdminMemberResponse::from)
                .toList();
    }

    @Transactional
    public User updateMe(Long id, String phone, boolean notifyEnabled) {
        User user = findById(id);
        user.changePhone(phone);
        user.changeNotify(notifyEnabled);
        return user;
    }
}
