package com.hrmanager.auth.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.hrmanager.auth.dto.ChangePasswordRequest;
import com.hrmanager.auth.dto.CurrentUser;
import com.hrmanager.auth.dto.LoginRequest;
import com.hrmanager.auth.dto.LoginResult;
import com.hrmanager.user.dto.UserBrief;
import com.hrmanager.auth.service.AuthService;
import com.hrmanager.common.ApiResponse;
import com.hrmanager.common.LoginUser;
import com.hrmanager.common.Req;
import com.hrmanager.common.SessionKeys;
import com.hrmanager.common.SessionUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

@Tag(name = "认证", description = "登录, 退出和密码")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "登录", description = "成功后写入会话 Cookie. 连续 5 次密码错误锁定 15 分钟.")
    @SecurityRequirements
    @PostMapping("/login")
    public ApiResponse<LoginResult> login(@RequestBody LoginRequest body, HttpServletRequest request) {
        LoginResult result = authService.login(Req.trim(body.getEmployeeNo()), Req.trim(body.getPassword()));
        UserBrief user = result.getUser();
        LoginUser loginUser = new LoginUser(
                user.getId(),
                user.getEmployeeNo(),
                user.getName(),
                user.getDepartmentId(),
                result.getRoleCode(),
                result.getPermissions(),
                result.isMustChangePassword()
        );
        HttpSession session = request.getSession(true);
        request.changeSessionId();
        session.setAttribute(SessionKeys.LOGIN_USER, loginUser);
        return ApiResponse.ok(result);
    }

    @Operation(summary = "退出登录")
    @SecurityRequirements
    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ApiResponse.ok();
    }

    @Operation(summary = "当前用户信息")
    @GetMapping("/me")
    public ApiResponse<CurrentUser> me(HttpServletRequest request) {
        return ApiResponse.ok(authService.me(SessionUtil.current(request)));
    }

    @Operation(summary = "修改本人密码", description = "新密码不能与原密码或初始密码相同.")
    @PostMapping("/change-password")
    public ApiResponse<Void> changePassword(@RequestBody ChangePasswordRequest body, HttpServletRequest request) {
        LoginUser loginUser = SessionUtil.current(request);
        authService.changePassword(loginUser.getId(), Req.trim(body.getOldPassword()), Req.trim(body.getNewPassword()));
        loginUser.setMustChangePassword(false);
        request.getSession(true).setAttribute(SessionKeys.LOGIN_USER, loginUser);
        return ApiResponse.ok();
    }
}
