package com.Portfolio.OBBangDo.config;

import com.Portfolio.OBBangDo.entity.User;
import com.Portfolio.OBBangDo.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminInitializer implements CommandLineRunner {   // 서버 켜질 때 딱 한 번 run() 실행

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public AdminInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder,
                            @Value("${ADMIN_EMAIL:}") String adminEmail,
                            @Value("${ADMIN_PASSWORD:}") String adminPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) {
        if (adminEmail.isBlank() || adminPassword.isBlank()) return;   // 설정 없으면 아무것도 안 함
        if (userRepository.existsByEmail(adminEmail)) return;          // 이미 있으면 안 만듦

        User admin = new User(adminEmail, passwordEncoder.encode(adminPassword), "관리자", "010-0000-0000");
        admin.changeRole("ADMIN");
        userRepository.save(admin);
    }
}