package com.yuno.aichat.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class StartupChecks implements CommandLineRunner {
    private final JdbcTemplate jdbcTemplate;
    private final StringRedisTemplate stringRedisTemplate;

    public StartupChecks(JdbcTemplate jdbcTemplate, StringRedisTemplate stringRedisTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    public void run(String... args) {
        Integer configCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM bot_global_config", Integer.class);
        System.out.println("数据库连接检查成功，bot_global_config数量：" + configCount);
        try {
            String pong = stringRedisTemplate.getConnectionFactory().getConnection().ping();
            System.out.println("Redis连接检查成功，响应=" + pong);
        } catch (Exception e) {
            System.err.println("Redis连接检查失败，运行时功能将降级：" + e.getMessage());
        }
        System.out.println("后台配置页：http://127.0.0.1:8080/bot-admin/index.html");
    }
}
