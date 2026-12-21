package com.Portfolio.OBBangDo.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaController {
    @GetMapping({"/", "/catalog", "/auth", "/profile", "/guide", "/cart", "/orders",
            "/admin", "/admin/**", "/products/**"})
    public String forward() {
        return "forward:/index.html";
    }
}