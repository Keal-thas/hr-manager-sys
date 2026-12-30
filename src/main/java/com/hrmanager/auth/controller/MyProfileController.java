package com.hrmanager.auth.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.hrmanager.auth.dto.CurrentUser;
import com.hrmanager.user.dto.ProfileUpdateRequest;
import com.hrmanager.auth.service.AuthService;
import com.hrmanager.common.ApiResponse;
import com.hrmanager.common.Req;
import com.hrmanager.common.SessionUtil;
import com.hrmanager.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

@Tag(name = "个人中心", description = "本人资料")
@RestController
@RequestMapping("/api/external/my/profile")
@RequiredArgsConstructor
public class MyProfileController {

    private final AuthService authService;
    private final UserService userService;

    @Operation(summary = "本人资料")
    @GetMapping
    public ApiResponse<CurrentUser> get(HttpServletRequest request) {
        return ApiResponse.ok(authService.me(SessionUtil.current(request)));
    }

    @Operation(summary = "修改本人联系方式")
    @PostMapping
    public ApiResponse<CurrentUser> update(@RequestBody ProfileUpdateRequest body, HttpServletRequest request) {
        userService.updateProfile(SessionUtil.current(request).getId(), Req.trim(body.getPhone()), Req.trim(body.getEmail()));
        return ApiResponse.ok(authService.me(SessionUtil.current(request)));
    }
}
