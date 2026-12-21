package com.Portfolio.OBBangDo.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import java.time.LocalDateTime;

@Entity                      // Entity = DB에 들낙하는 형태 에용
@Table(name = "users")       // 테이블 이름은 users 랍니다
public class User {
    @Id                      // PK 입니다
    @GeneratedValue(strategy = GenerationType.IDENTITY) // 알아서 번호 맥일게요
    private Long id;                 // 이 컬럼 이름은 id 입니다

    @Column(nullable = true, length = 500, unique = true) // 나 컬럼이요 - 카카오 로그인하면 안써도 되어서 널러블 - 트루
    @Email                                 // 이메일 이구요
    private String email;                  // 이름도 이메일 이지요

    @Column(nullable = true, length = 100) // 비밀번호 - 카톡 로그인시 안쓸거라 마찬가지로 널러블 - 트루
    private String password;               // 반드시 BCy 머시깽이로 암호화 해야함

    @Column(nullable = false, length = 100) // 이름
    private String name;

    @Column(nullable = false, length = 20) // 휴대폰 번호
    private String phone;

    @Column(nullable = false, name = "terms_agreed_at")            // 약관 동의 시각
    private LocalDateTime termsAgreedAt;

    @Column(nullable = false, name = "notify_enabled")              // 알림 받으쉴?
    private boolean notifyEnabled = true;

    @Column(nullable = false)              // USER 인지 ADMIN 인지
    private String role = "USER";

    @Column(nullable = true, length = 500, unique = true, name = "kakao_id") // 카카오ID 마찬가지로 널러블 허용
    private String kakaoId;

    @Column(nullable = false)              // ACTIVE(정상), DORMANT(휴면), SUSPENDED(정지), WITHDRAWN(탈퇴)
    private String status = "ACTIVE";

    @Column(name = "point_balance")       // 사용 가능한 확정 잔액
    private int pointBalance = 0;

    @Column(updatable = false, name = "created_at")            // 가입일
    private LocalDateTime createdAt;

    public User() {}                       // 기본 생성자


    public User(String email, String password, String name, String phone) { // 이메일로 로그인
        this.email = email;
        this.password = password;
        this.name = name;
        this.phone = phone;
    }

    public User(String name, String phone, String kakaoId) {               // 카카오로 로그인
        this.name = name;
        this.phone = phone;
        this.kakaoId = kakaoId;
    }

    @PrePersist
    void created(){
        createdAt = LocalDateTime.now();       // DB에 넣기 전 날 실행하시오~ : 생성 시간은 바로 지금이오
        termsAgreedAt = createdAt;           // 약관 동의 시간도 지금이오~
    }

    public Long getId() {
        return id;
    }          // 게터는 일단 싹다 넣었어용

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    public LocalDateTime getTermsAgreedAt() {
        return termsAgreedAt;
    }

    public boolean isNotifyEnabled() {
        return notifyEnabled;
    }

    public String getRole() {
        return role;
    }

    public String getKakaoId() {
        return kakaoId;
    }

    public String getStatus() {
        return status;
    }

    public int getPointBalance() {
        return pointBalance;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void changePhone(String phone) { this.phone = phone; }
    public void changeNotify(boolean enabled) { this.notifyEnabled = enabled; }
    public void changeStatus(String status) { this.status = status; }
    public void addPoint(int amount) { this.pointBalance += amount; }

    public void changeRole(String role) { this.role = role; } // 서버 켜질때 관리자 계정 없으면 자동 생성
}
