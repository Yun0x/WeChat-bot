package com.yuno.aichat.controller;

import com.yuno.aichat.admin.AdminAuthService;
import com.yuno.aichat.admin.AdminConfigService;
import com.yuno.aichat.common.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
public class AdminApiController {
    private final AdminAuthService authService;
    private final AdminConfigService configService;

    public AdminApiController(AdminAuthService authService, AdminConfigService configService) {
        this.authService = authService;
        this.configService = configService;
    }

    @PostMapping("/api/admin/login")
    public ApiResult<Map<String, String>> login(@RequestBody Map<String, Object> body) {
        String token = authService.login(text(body, "username"), text(body, "password"));
        if (token == null) {
            return ApiResult.error(401, "登录失败");
        }
        Map<String, String> data = new HashMap<String, String>();
        data.put("token", token);
        return ApiResult.success(data);
    }

    @GetMapping("/api/admin/config/snapshot")
    public ApiResult<Object> snapshot(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        if (!authService.valid(token)) return unauthorized();
        return ApiResult.success(configService.snapshot());
    }

    @PostMapping("/api/admin/global-config/save")
    public ApiResult<Object> saveGlobal(@RequestHeader(value = "X-Admin-Token", required = false) String token, @RequestBody Map<String, Object> body) {
        if (!authService.valid(token)) return unauthorized();
        configService.saveGlobal(body);
        return ApiResult.success(null);
    }

    @PostMapping("/api/admin/config/reload")
    public ApiResult<Object> reload(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        if (!authService.valid(token)) return unauthorized();
        configService.reload();
        return ApiResult.success(null);
    }

    private ApiResult<Object> unauthorized() {
        return ApiResult.error(401, "未登录");
    }

    private String text(Map<String, Object> body, String key) {
        Object value = body.get(key);
        return value == null ? "" : String.valueOf(value);
    }
}
