package com.Portfolio.OBBangDo.repository;

import com.Portfolio.OBBangDo.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
                              // 레포지토리구요, 상속받아서 USER 랑 Long 만 쓸거에용
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);     // 이메일 이거 있니 없니? - 로그인 할 때

    boolean existsByEmail(String email); // 이메일 이거 중복이니? - 회원가입 할 때

}

