package com.homestay.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.homestay.auth.jwt.JwtUserDetails;
import com.homestay.common.exception.BusinessException;
import com.homestay.common.result.ResultCode;
import com.homestay.user.entity.User;
import com.homestay.user.mapper.UserMapper;
import com.homestay.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final UserMapper userMapper;

    @Override
    public User getByUsername(String username) {
        return userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
    }

    @Override
    public User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        JwtUserDetails details = (JwtUserDetails) auth.getPrincipal();
        User user = userMapper.selectById(details.getId());
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        return user;
    }

    @Override
    public boolean updateProfile(User user) {
        User current = getCurrentUser();
        user.setId(current.getId());
        user.setPassword(null);
        user.setUsername(null);
        user.setRole(null);
        user.setStatus(null);
        user.setUpdateTime(null);
        return updateById(user);
    }
}
