package com.yuno.aichat.admin;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.repository.AdminRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.security.MessageDigest;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AdminAuthService {
    private final AdminRepository adminRepository;
    private final Map<String, Long> tokens = new ConcurrentHashMap<String, Long>();

    @Value("${admin.init-username:}")
    private String initUsername;

    @Value("${admin.init-password:}")
    private String initPassword;

    public AdminAuthService(AdminRepository adminRepository) {
        this.adminRepository = adminRepository;
    }

    @PostConstruct
    public void initAdmin() {
        if (StringUtil.isNotBlank(initUsername) && StringUtil.isNotBlank(initPassword)) {
            adminRepository.upsertUser(initUsername.trim(), sha256(initPassword), initUsername.trim());
            System.out.println("后台管理员初始化完成：username=" + initUsername.trim());
        } else {
            System.out.println("后台管理员初始化跳过：请设置 BOT_ADMIN_INIT_USERNAME 和 BOT_ADMIN_INIT_PASSWORD");
        }
    }

    public String login(String username, String password) {
        if (StringUtil.isBlank(username) || StringUtil.isBlank(password)) {
            return null;
        }
        Map<String, Object> user = adminRepository.findUser(username.trim());
        if (user.isEmpty()) {
            return null;
        }
        String expected = String.valueOf(user.get("password_hash"));
        if (!expected.equals(sha256(password))) {
            return null;
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        tokens.put(token, System.currentTimeMillis() + 12L * 60L * 60L * 1000L);
        return token;
    }

    public boolean valid(String token) {
        if (StringUtil.isBlank(token)) {
            return false;
        }
        Long expire = tokens.get(token);
        if (expire == null || expire < System.currentTimeMillis()) {
            tokens.remove(token);
            return false;
        }
        return true;
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    sb.append('0');
                }
                sb.append(hex);
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("密码哈希失败", e);
        }
    }
}
