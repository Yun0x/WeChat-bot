package com.yuno.aichat.controller;

import com.yuno.aichat.admin.AdminAuthService;
import com.yuno.aichat.admin.AdminConfigService;
import com.yuno.aichat.common.ApiResult;
import com.yuno.aichat.domain.PersonaRecord;
import com.yuno.aichat.repository.BotConfigRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class PersonaAdminController {
    private final AdminAuthService authService;
    private final AdminConfigService configService;
    private final BotConfigRepository configRepository;

    public PersonaAdminController(AdminAuthService authService, AdminConfigService configService, BotConfigRepository configRepository) {
        this.authService = authService;
        this.configService = configService;
        this.configRepository = configRepository;
    }

    @GetMapping("/api/admin/personas")
    public ApiResult<Object> page(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        if (!authService.valid(token)) return unauthorized();
        return ApiResult.success(configService.listPersonas());
    }

    @GetMapping("/api/admin/personas/detail/{id}")
    public ApiResult<Object> detail(@RequestHeader(value = "X-Admin-Token", required = false) String token, @PathVariable("id") Long id) {
        if (!authService.valid(token)) return unauthorized();
        PersonaRecord persona = configRepository.findPersonaById(id);
        return ApiResult.success(persona);
    }

    @PostMapping("/api/admin/personas/save")
    public ApiResult<Object> save(@RequestHeader(value = "X-Admin-Token", required = false) String token, @RequestBody Map<String, Object> body) {
        if (!authService.valid(token)) return unauthorized();
        return ApiResult.success(configService.savePersona(body));
    }

    @PostMapping("/api/admin/personas/delete")
    public ApiResult<Object> delete(@RequestHeader(value = "X-Admin-Token", required = false) String token, @RequestBody Map<String, Object> body) {
        if (!authService.valid(token)) return unauthorized();
        configService.deletePersona(body);
        return ApiResult.success(null);
    }

    @GetMapping("/api/admin/personas/options")
    public ApiResult<Object> options(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        if (!authService.valid(token)) return unauthorized();
        return ApiResult.success(configService.options("personas"));
    }

    @PostMapping("/api/admin/personas/preview")
    public ApiResult<Object> preview(@RequestHeader(value = "X-Admin-Token", required = false) String token, @RequestBody Map<String, Object> body) {
        if (!authService.valid(token)) return unauthorized();
        return ApiResult.success(configService.previewPersona(body));
    }

    private ApiResult<Object> unauthorized() {
        return ApiResult.error(401, "未登录");
    }
}
