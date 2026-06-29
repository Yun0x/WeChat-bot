package com.yuno.aichat.controller;

import com.yuno.aichat.admin.AdminAuthService;
import com.yuno.aichat.admin.AdminConfigService;
import com.yuno.aichat.command.CommandRegistry;
import com.yuno.aichat.common.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CommandAdminController {
    private final AdminAuthService authService;
    private final AdminConfigService configService;
    private final CommandRegistry commandRegistry;

    public CommandAdminController(AdminAuthService authService, AdminConfigService configService, CommandRegistry commandRegistry) {
        this.authService = authService;
        this.configService = configService;
        this.commandRegistry = commandRegistry;
    }

    @GetMapping("/api/admin/commands")
    public ApiResult<Object> commands(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        if (!authService.valid(token)) return ApiResult.error(401, "未登录");
        return ApiResult.success(commandRegistry.all());
    }

    @GetMapping("/api/admin/options/reply-policies")
    public ApiResult<Object> replyPolicies(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        if (!authService.valid(token)) return ApiResult.error(401, "未登录");
        return ApiResult.success(configService.replyPolicies());
    }

    @GetMapping("/api/admin/options/persona-scopes")
    public ApiResult<Object> personaScopes(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        if (!authService.valid(token)) return ApiResult.error(401, "未登录");
        return ApiResult.success(configService.personaScopes());
    }
}
