package com.yuno.aichat.controller;

import com.yuno.aichat.admin.AdminAuthService;
import com.yuno.aichat.admin.AdminConfigService;
import com.yuno.aichat.common.ApiResult;
import com.yuno.aichat.domain.MediaAsset;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class MediaAdminController {
    private final AdminAuthService authService;
    private final AdminConfigService configService;

    public MediaAdminController(AdminAuthService authService, AdminConfigService configService) {
        this.authService = authService;
        this.configService = configService;
    }

    @GetMapping("/api/admin/media")
    public ApiResult<Object> media(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        if (!authService.valid(token)) return ApiResult.error(401, "未登录");
        return ApiResult.success(configService.listMediaAssets());
    }

    @PostMapping("/api/admin/media/save")
    public ApiResult<Object> save(@RequestHeader(value = "X-Admin-Token", required = false) String token, @RequestBody MediaAsset asset) {
        if (!authService.valid(token)) return ApiResult.error(401, "未登录");
        configService.saveMediaAsset(asset);
        return ApiResult.success(null);
    }

    @PostMapping("/api/admin/media/delete")
    public ApiResult<Object> delete(@RequestHeader(value = "X-Admin-Token", required = false) String token, @RequestBody Map<String, Object> body) {
        if (!authService.valid(token)) return ApiResult.error(401, "未登录");
        configService.deleteMediaAsset(body);
        return ApiResult.success(null);
    }
}
