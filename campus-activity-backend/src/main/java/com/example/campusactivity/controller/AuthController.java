package com.example.campusactivity.controller;

import com.example.campusactivity.common.Result;
import com.example.campusactivity.dto.ChangePasswordRequest;
import com.example.campusactivity.dto.LoginRequest;
import com.example.campusactivity.dto.OrganizerApplicationRequest;
import com.example.campusactivity.dto.RegisterRequest;
import com.example.campusactivity.entity.OrganizerApplication;
import com.example.campusactivity.service.AuthService;
import com.example.campusactivity.vo.LoginVO;
import com.example.campusactivity.vo.UserVO;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "认证与组织者申请")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/auth/register")
    public Result<UserVO> register(@Valid @RequestBody RegisterRequest request) {
        return Result.success("注册成功，请登录", authService.register(request));
    }

    @PostMapping("/auth/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest request) {
        return Result.success(authService.login(request));
    }

    @PostMapping("/auth/logout")
    public Result<Void> logout() {
        authService.logout();
        return Result.successMessage("退出登录成功", null);
    }

    @GetMapping("/auth/me")
    public Result<UserVO> me() {
        return Result.success(authService.me());
    }

    @PutMapping("/auth/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(request);
        return Result.successMessage("密码修改成功，请重新登录", null);
    }

    @PostMapping("/organizer-applications")
    public Result<OrganizerApplication> applyOrganizer(@Valid @RequestBody OrganizerApplicationRequest request) {
        return Result.success("申请已提交，等待管理员审批", authService.applyOrganizer(request));
    }

    @GetMapping("/organizer-applications/my")
    public Result<OrganizerApplication> myApplication() {
        return Result.success(authService.myLatestApplication());
    }
}
