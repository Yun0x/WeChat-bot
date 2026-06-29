package com.yuno.aichat.controller;

import com.yuno.aichat.admin.AdminAuthService;
import com.yuno.aichat.common.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
public class SummaryController {
    private final AdminAuthService authService;

    public SummaryController(AdminAuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/api/admin/summary/status")
    public ApiResult<Object> status(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        if (!authService.valid(token)) return ApiResult.error(401, "未登录");
        Map<String, Object> data = new HashMap<String, Object>();
        data.put("enabledCommands", new String[]{"/总结", "/总结今天", "/总结最近", "/总结这个人", "/总结内容"});
        data.put("contextLimit", 300);
        return ApiResult.success(data);
    }
}
