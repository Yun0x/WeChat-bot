package com.yuno.aichat.controller;

import com.yuno.aichat.admin.AdminAuthService;
import com.yuno.aichat.admin.AdminConfigService;
import com.yuno.aichat.common.ApiResult;
import com.yuno.aichat.common.StringUtil;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class IdentityAdminController {
    private final AdminAuthService authService;
    private final AdminConfigService configService;

    public IdentityAdminController(AdminAuthService authService, AdminConfigService configService) {
        this.authService = authService;
        this.configService = configService;
    }

    @GetMapping("/api/admin/identities")
    public ApiResult<Object> identities(@RequestHeader(value = "X-Admin-Token", required = false) String token,
                                        @RequestParam(value = "roomName", required = false) String roomName,
                                        @RequestParam(value = "unresolved", required = false) Boolean unresolved) {
        if (!authService.valid(token)) return ApiResult.error(401, "未登录");
        return ApiResult.success(configService.listIdentityProfiles(roomName, unresolved));
    }

    @PostMapping({"/api/admin/identities/save", "/api/admin/identities/resolve"})
    public ApiResult<Object> save(@RequestHeader(value = "X-Admin-Token", required = false) String token, @RequestBody Map<String, Object> body) {
        if (!authService.valid(token)) return ApiResult.error(401, "未登录");
        String error = configService.resolveIdentity(body);
        if (StringUtil.isNotBlank(error)) {
            return ApiResult.error(400, error);
        }
        return ApiResult.success(null);
    }

    @PostMapping("/api/admin/identities/resolve-from-event")
    public ApiResult<Object> resolveFromEvent(@RequestHeader(value = "X-Admin-Token", required = false) String token,
                                              @RequestBody Map<String, Object> body) {
        if (!authService.valid(token)) return ApiResult.error(401, "未登录");
        return ApiResult.success(configService.resolveIdentityFromEvent(body));
    }

    @GetMapping("/api/admin/identities/options")
    public ApiResult<Object> options(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        if (!authService.valid(token)) return ApiResult.error(401, "未登录");
        return ApiResult.success(configService.options("identities"));
    }
}
