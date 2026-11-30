package com.homestay.user.controller;

import com.homestay.common.result.Result;
import com.homestay.user.entity.User;
import com.homestay.user.service.UserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Api(tags = "用户中心")
public class UserController {

    private final UserService userService;

    @GetMapping("/profile")
    @ApiOperation("获取当前用户信息")
    public Result<User> getProfile() {
        User user = userService.getCurrentUser();
        user.setPassword(null);
        return Result.success(user);
    }

    @PutMapping("/profile")
    @ApiOperation("更新个人信息")
    public Result<Void> updateProfile(@RequestBody User user) {
        userService.updateProfile(user);
        return Result.success("更新成功");
    }
}
