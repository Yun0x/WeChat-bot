package com.yuno.aichat.controller;

import com.yuno.aichat.admin.AdminAuthService;
import com.yuno.aichat.admin.AdminConfigService;
import com.yuno.aichat.common.ApiResult;
import com.yuno.aichat.domain.RoomConfig;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RoomAdminController {
    private final AdminAuthService authService;
    private final AdminConfigService configService;

    public RoomAdminController(AdminAuthService authService, AdminConfigService configService) {
        this.authService = authService;
        this.configService = configService;
    }

    @GetMapping("/api/admin/rooms")
    public ApiResult<Object> rooms(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        if (!authService.valid(token)) return ApiResult.error(401, "未登录");
        return ApiResult.success(configService.listRooms());
    }

    @PostMapping("/api/admin/rooms/save")
    public ApiResult<Object> save(@RequestHeader(value = "X-Admin-Token", required = false) String token, @RequestBody RoomConfig config) {
        if (!authService.valid(token)) return ApiResult.error(401, "未登录");
        configService.saveRoom(config);
        return ApiResult.success(null);
    }

    @GetMapping("/api/admin/rooms/options")
    public ApiResult<Object> options(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        if (!authService.valid(token)) return ApiResult.error(401, "未登录");
        return ApiResult.success(configService.options("rooms"));
    }
}
