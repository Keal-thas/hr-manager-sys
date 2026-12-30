package com.hrmanager.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String SESSION_SCHEME = "session";

    private static final String DESCRIPTION = String.join("\n",
            "## 认证",
            "先调用 `POST /api/internal/auth/login`, 服务端写入会话 Cookie `JSESSIONID`, 后续请求携带该 Cookie.",
            "在本页面调用登录接口后浏览器会自动携带, 无需点击 Authorize.",
            "",
            "`mustChangePassword` 为 true 时, 只能访问当前用户, 修改密码和退出接口.",
            "`/api/internal/admin/**` 还需要对应的菜单权限编码, 见各分组说明.",
            "",
            "## 请求方法",
            "只使用 GET 和 POST: 查询用 GET, 其余一律 POST, 动作名在路径末尾. 路径固定, ID 用查询参数传递.",
            "",
            "## 响应",
            "JSON 接口统一返回 `{code, message, data}`, `code` 为 0 表示成功. 文件下载接口直接返回文件.",
            "",
            "| HTTP 状态 | 含义 |",
            "|---|---|",
            "| 200 | 成功 |",
            "| 400 | 参数或业务规则错误, 原因见 `message` |",
            "| 401 | 未登录 |",
            "| 403 | 无权限或需要先修改初始密码 |",
            "| 500 | 服务器内部错误 |",
            "",
            "## 时间",
            "时区为 Asia/Shanghai.");

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("人事综合管理系统 API")
                        .version("0.0.1")
                        .description(DESCRIPTION))
                .components(new Components()
                        .addSecuritySchemes(SESSION_SCHEME, new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.COOKIE)
                                .name("JSESSIONID")))
                .addSecurityItem(new SecurityRequirement().addList(SESSION_SCHEME));
    }
}
