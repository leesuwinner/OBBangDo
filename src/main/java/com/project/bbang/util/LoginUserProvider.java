package com.project.bbang.util;

import org.springframework.web.context.request.ServletRequestAttributes;

import org.springframework.web.context.request.RequestContextHolder;

import jakarta.servlet.http.HttpSession;

import com.project.bbang.validator.partD.OrderAccessValidator;

import org.springframework.stereotype.Component;

@Component
public class LoginUserProvider {
    private final OrderAccessValidator orderAccessValidator;

    public LoginUserProvider(OrderAccessValidator orderAccessValidator) {
        this.orderAccessValidator = orderAccessValidator;
    }

    // Temporary C+D session contract. B must connect its real authentication.
    public Long getUserId() {
        Long userId = readSessionUserId();
        orderAccessValidator.validateLogin(userId);
        return userId;
    }

    public Long getAdminUserId() {
        Long userId = readSessionUserId();
        orderAccessValidator.validateAdmin(userId);
        return userId;
    }

    private Long readSessionUserId() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return null;
        }
        HttpSession session = attributes.getRequest().getSession(false);
        Object value = session == null ? null : session.getAttribute("loginUserId");
        return value instanceof Long id ? id : null;
    }
}