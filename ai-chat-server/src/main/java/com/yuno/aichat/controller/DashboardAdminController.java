package com.yuno.aichat.controller;

import com.yuno.aichat.admin.AdminAuthService;
import com.yuno.aichat.admin.AdminConfigService;
import com.yuno.aichat.common.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DashboardAdminController {
    private final AdminAuthService authService;
    private final AdminConfigService configService;

    public DashboardAdminController(AdminAuthService authService, AdminConfigService configService) {
        this.authService = authService;
        this.configService = configService;
    }

    @GetMapping("/api/admin/dashboard")
    public ApiResult<Object> dashboard(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        if (!authService.valid(token)) return ApiResult.error(401, "未登录");
        return ApiResult.success(configService.dashboard());
    }
}
