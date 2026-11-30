package com.homestay.favorite.controller;

import com.homestay.common.result.Result;
import com.homestay.favorite.entity.Favorite;
import com.homestay.favorite.service.FavoriteService;
import com.homestay.user.entity.User;
import com.homestay.user.service.UserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Api(tags = "收藏管理")
public class FavoriteController {

    private final FavoriteService favoriteService;
    private final UserService userService;

    @PostMapping("/favorites/{propertyId}")
    @ApiOperation("收藏房源")
    public Result<Favorite> addFavorite(@PathVariable Long propertyId) {
        User current = userService.getCurrentUser();
        return Result.success(favoriteService.addFavorite(current.getId(), propertyId));
    }

    @DeleteMapping("/favorites/{propertyId}")
    @ApiOperation("取消收藏")
    public Result<Void> removeFavorite(@PathVariable Long propertyId) {
        User current = userService.getCurrentUser();
        favoriteService.removeFavorite(current.getId(), propertyId);
        return Result.success("已取消收藏");
    }

    @GetMapping("/favorites")
    @ApiOperation("我的收藏列表")
    public Result<List<Favorite>> getFavorites() {
        User current = userService.getCurrentUser();
        return Result.success(favoriteService.getUserFavorites(current.getId()));
    }

    @GetMapping("/favorites/{propertyId}/check")
    @ApiOperation("检查是否已收藏")
    public Result<Boolean> checkFavorite(@PathVariable Long propertyId) {
        User current = userService.getCurrentUser();
        return Result.success(favoriteService.isFavorited(current.getId(), propertyId));
    }
}
