package com.homestay.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.homestay.user.entity.User;

public interface UserService extends IService<User> {
    User getByUsername(String username);
    User getCurrentUser();
    boolean updateProfile(User user);
}
