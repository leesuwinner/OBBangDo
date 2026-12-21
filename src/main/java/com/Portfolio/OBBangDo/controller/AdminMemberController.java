package com.Portfolio.OBBangDo.controller;

import com.Portfolio.OBBangDo.dto.AdminMemberResponse;
import com.Portfolio.OBBangDo.dto.PointAdjustRequest;
import com.Portfolio.OBBangDo.dto.PointHistoryResponse;
import com.Portfolio.OBBangDo.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import com.Portfolio.OBBangDo.service.PointService;

@RestController
@RequestMapping("/api/admin/members")
public class AdminMemberController {
    private final UserService userService;
    private final PointService pointService;

    public AdminMemberController(UserService userService, PointService pointService) {
        this.userService = userService;
        this.pointService = pointService;                  // 추가
    }

    @GetMapping
    public List<AdminMemberResponse> list() {
        return userService.findAllMembers();
    }

    @GetMapping("/{id}/points")
    public List<PointHistoryResponse> points(@PathVariable Long id) {
        return pointService.findHistory(id);
    }

    @PostMapping("/{id}/points")
    public AdminMemberResponse adjust(@PathVariable Long id, @Valid @RequestBody PointAdjustRequest req) {
        return AdminMemberResponse.from(pointService.adjust(id, req.amount(), req.reason()));
    }
}