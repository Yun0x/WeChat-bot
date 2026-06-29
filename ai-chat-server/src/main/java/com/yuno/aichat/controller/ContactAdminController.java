package com.yuno.aichat.controller;

import com.yuno.aichat.admin.AdminAuthService;
import com.yuno.aichat.admin.AdminConfigService;
import com.yuno.aichat.common.ApiResult;
import com.yuno.aichat.domain.ContactConfig;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ContactAdminController {
    private final AdminAuthService authService;
    private final AdminConfigService configService;

    public ContactAdminController(AdminAuthService authService, AdminConfigService configService) {
        this.authService = authService;
        this.configService = configService;
    }

    @GetMapping("/api/admin/contacts")
    public ApiResult<Object> contacts(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        if (!authService.valid(token)) return ApiResult.error(401, "未登录");
        return ApiResult.success(configService.listContacts());
    }

    @PostMapping("/api/admin/contacts/save")
    public ApiResult<Object> save(@RequestHeader(value = "X-Admin-Token", required = false) String token, @RequestBody ContactConfig config) {
        if (!authService.valid(token)) return ApiResult.error(401, "未登录");
        configService.saveContact(config);
        return ApiResult.success(null);
    }

    @GetMapping("/api/admin/contacts/options")
    public ApiResult<Object> options(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        if (!authService.valid(token)) return ApiResult.error(401, "未登录");
        return ApiResult.success(configService.options("contacts"));
    }
}
