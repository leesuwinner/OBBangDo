package com.Portfolio.OBBangDo.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank(message = "이름을 입력하세요")
        @Size(max = 50)
        String name,

        @NotBlank(message = "이메일을 입력하세요")
        @Size(max = 200)
        @Email(message = "이메일 형식이 아닙니다")
        String email,

        @NotBlank(message = "비밀번호를 입력하세요")
        @Size(min = 8, max = 100, message = "비밀번호는 8~100자여야 합니다")
        String password,

        @NotBlank(message = "휴대폰 번호를 입력하세요")
        @Size(max = 20)
        String phone,

        @AssertTrue(message = "약관에 동의해야 가입할 수 있습니다")
        boolean termsAgreed
) {}
