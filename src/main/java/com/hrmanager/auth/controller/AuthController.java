package com.hrmanager.auth.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.hrmanager.auth.dto.ChangePasswordRequest;
import com.hrmanager.auth.dto.CurrentUser;
import com.hrmanager.auth.dto.LoginRequest;
import com.hrmanager.auth.dto.LoginResult;
import com.hrmanager.auth.dto.WeComLoginRequest;
import com.hrmanager.auth.service.AuthService;
import com.hrmanager.auth.service.WeComLoginService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

@Tag(name = "认证", description = "登录, 退出和密码")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final WeComLoginService weComLoginService;

    @Operation(summary = "登录", description = "成功后写入会话 Cookie. 连续 5 次密码错误锁定 15 分钟.")
    @SecurityRequirements
    @PostMapping("/int/auth/login")
    public ApiResponse<LoginResult> login(@RequestBody LoginRequest body, HttpServletRequest request) {
        return ApiResponse.ok(startSession(request,
                authService.login(Req.trim(body.getEmployeeNo()), Req.trim(body.getPassword()))));
    }

    @Operation(summary = "企业微信免密登录", description = "用企微授权 code (H5 网页授权或小程序 wx.qy.login) 换成员 UserID 并登录, 不需要密码. 需要启用并配置企业微信.")
    @SecurityRequirements
    @PostMapping("/ext/auth/wecom-login")
    public ApiResponse<LoginResult> wecomLogin(@RequestBody WeComLoginRequest body, HttpServletRequest request) {
        return ApiResponse.ok(startSession(request, weComLoginService.login(Req.trim(body.getCode()), body.isOauth())));
    }

    @Operation(summary = "企业微信网页授权入口", description = "返回授权跳转地址; 企业微信未启用时 data 为空, 前端改用工号密码登录.")
    @SecurityRequirements
    @GetMapping("/ext/auth/wecom-entry")
    public ApiResponse<String> wecomEntry(@RequestParam String redirectUri) {
        return ApiResponse.ok(weComLoginService.oauthUrl(redirectUri));
    }

    private LoginResult startSession(HttpServletRequest request, LoginResult result) {
        HttpSession session = request.getSession(true);
        request.changeSessionId();
        session.setAttribute(SessionKeys.USER_ID, result.getLoginUser().getId());
        session.setAttribute(SessionKeys.SESSION_VERSION, result.getLoginUser().getSessionVersion());
        session.setAttribute(SessionKeys.LOGIN_AT, System.currentTimeMillis());
        return result;
    }

    @Operation(summary = "退出登录")
    @SecurityRequirements
    @PostMapping("/int/auth/logout")
    public ApiResponse<Void> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ApiResponse.ok();
    }

    @Operation(summary = "当前用户信息")
    @GetMapping("/ext/auth/me")
    public ApiResponse<CurrentUser> me(HttpServletRequest request) {
        return ApiResponse.ok(authService.me(SessionUtil.current(request)));
    }

    @Operation(summary = "修改本人密码", description = "新密码不能与原密码或初始密码相同.")
    @PostMapping("/int/auth/change-password")
    public ApiResponse<Void> changePassword(@RequestBody ChangePasswordRequest body, HttpServletRequest request) {
        LoginUser loginUser = SessionUtil.current(request);
        int sessionVersion = authService.changePassword(loginUser.getId(), Req.trim(body.getOldPassword()), Req.trim(body.getNewPassword()));
        request.getSession(true).setAttribute(SessionKeys.SESSION_VERSION, sessionVersion);
        return ApiResponse.ok();
    }
}
