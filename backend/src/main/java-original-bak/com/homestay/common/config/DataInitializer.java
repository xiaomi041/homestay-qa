package com.homestay.common.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.homestay.user.entity.User;
import com.homestay.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userMapper.selectCount(new LambdaQueryWrapper<>()) == 0) {
            log.info("数据库为空，初始化默认用户...");

            createUser("admin", "123456", "系统管理员", 2);
            createUser("landlord", "123456", "张房东", 1);
            createUser("tenant", "123456", "李租客", 0);

            log.info("默认用户初始化完成 (admin/landlord/tenant, 密码均为 123456)");
        } else {
            log.info("数据库已有用户数据，跳过初始化");
        }
    }

    private void createUser(String username, String rawPassword, String realName, int role) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRealName(realName);
        user.setRole(role);
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        userMapper.insert(user);
        log.info("  创建用户: {} / role={}", username, role);
    }
}
