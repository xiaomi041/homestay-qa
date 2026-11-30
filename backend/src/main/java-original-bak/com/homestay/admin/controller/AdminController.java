package com.homestay.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.homestay.common.result.Result;
import com.homestay.order.entity.Order;
import com.homestay.order.service.OrderService;
import com.homestay.property.entity.Property;
import com.homestay.property.service.PropertyService;
import com.homestay.review.entity.Review;
import com.homestay.review.service.ReviewService;
import com.homestay.user.entity.User;
import com.homestay.user.service.UserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Api(tags = "管理员管理")
public class AdminController {

    private final PropertyService propertyService;
    private final ReviewService reviewService;
    private final UserService userService;
    private final OrderService orderService;

    // ========== 房源审核 ==========

    @GetMapping("/properties")
    @ApiOperation("所有房源列表(含待审核)")
    public Result<List<Property>> getAllProperties(@RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<Property> wrapper = new LambdaQueryWrapper<Property>()
                .orderByDesc(Property::getCreateTime);
        if (status != null) {
            wrapper.eq(Property::getStatus, status);
        }
        return Result.success(propertyService.list(wrapper));
    }

    @PutMapping("/properties/{id}/audit")
    @ApiOperation("审核房源")
    public Result<Void> auditProperty(
            @PathVariable Long id,
            @RequestParam Integer status,
            @RequestParam(required = false) String auditMsg) {
        User admin = userService.getCurrentUser();
        propertyService.auditProperty(id, status, auditMsg, admin.getId());
        String msg = status == 1 ? "房源审核通过" : "房源审核驳回";
        return Result.success(msg);
    }

    // ========== 评价审核 ==========

    @GetMapping("/reviews")
    @ApiOperation("所有评价列表(含待审核)")
    public Result<List<Review>> getAllReviews(@RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<Review>()
                .orderByDesc(Review::getCreateTime);
        if (status != null) {
            wrapper.eq(Review::getStatus, status);
        }
        return Result.success(reviewService.list(wrapper));
    }

    @PutMapping("/reviews/{id}/audit")
    @ApiOperation("审核评价")
    public Result<Void> auditReview(
            @PathVariable Long id,
            @RequestParam Integer status,
            @RequestParam(required = false) String auditMsg) {
        User admin = userService.getCurrentUser();
        reviewService.auditReview(id, status, auditMsg, admin.getId());
        String msg = status == 1 ? "评价审核通过" : "评价审核驳回";
        return Result.success(msg);
    }

    // ========== 用户管理 ==========

    @GetMapping("/users")
    @ApiOperation("用户列表")
    public Result<List<User>> getAllUsers(@RequestParam(required = false) Integer role,
                                          @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .orderByDesc(User::getCreateTime);
        if (role != null) {
            wrapper.eq(User::getRole, role);
        }
        if (status != null) {
            wrapper.eq(User::getStatus, status);
        }
        List<User> users = userService.list(wrapper);
        users.forEach(u -> u.setPassword(null));
        return Result.success(users);
    }

    @PutMapping("/users/{id}/status")
    @ApiOperation("启用/禁用用户")
    public Result<Void> updateUserStatus(@PathVariable Long id, @RequestParam Integer status) {
        User user = userService.getById(id);
        if (user == null) {
            return Result.failed("用户不存在");
        }
        user.setStatus(status);
        userService.updateById(user);
        return Result.success(status == 1 ? "用户已启用" : "用户已禁用");
    }

    // ========== 订单管理 ==========

    @GetMapping("/orders")
    @ApiOperation("所有订单列表")
    public Result<List<Order>> getAllOrders(@RequestParam(required = false) Integer status) {
        return Result.success(orderService.getAllOrders(status));
    }

    // ========== 房东认证管理 ==========

    @GetMapping("/landlord/audits")
    @ApiOperation("待认证房东列表")
    public Result<List<User>> getPendingLandlordAudits() {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .eq(User::getRole, 1)
                .orderByDesc(User::getCreateTime);
        List<User> landlords = userService.list(wrapper);
        landlords.forEach(u -> u.setPassword(null));
        return Result.success(landlords);
    }

    // ========== 统计 ==========

    @GetMapping("/stats")
    @ApiOperation("数据统计")
    public Result<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();

        // 用户统计
        long totalUsers = userService.count();
        long totalTenants = userService.count(new LambdaQueryWrapper<User>().eq(User::getRole, 0));
        long totalLandlords = userService.count(new LambdaQueryWrapper<User>().eq(User::getRole, 1));
        stats.put("totalUsers", totalUsers);
        stats.put("totalTenants", totalTenants);
        stats.put("totalLandlords", totalLandlords);

        // 房源统计
        long totalProperties = propertyService.count();
        long pendingProperties = propertyService.count(
                new LambdaQueryWrapper<Property>().eq(Property::getStatus, 0));
        long onlineProperties = propertyService.count(
                new LambdaQueryWrapper<Property>().eq(Property::getStatus, 1));
        stats.put("totalProperties", totalProperties);
        stats.put("pendingProperties", pendingProperties);
        stats.put("onlineProperties", onlineProperties);

        // 订单统计
        long totalOrders = orderService.count();
        long paidOrders = orderService.count(
                new LambdaQueryWrapper<Order>().eq(Order::getStatus, 1));
        long cancelledOrders = orderService.count(
                new LambdaQueryWrapper<Order>().eq(Order::getStatus, 3));
        stats.put("totalOrders", totalOrders);
        stats.put("paidOrders", paidOrders);
        stats.put("cancelledOrders", cancelledOrders);

        // 评价统计
        long totalReviews = reviewService.count();
        long pendingReviews = reviewService.count(
                new LambdaQueryWrapper<Review>().eq(Review::getStatus, 0));
        stats.put("totalReviews", totalReviews);
        stats.put("pendingReviews", pendingReviews);

        // 收入统计(已完成订单)
        List<Order> paidOrdersList = orderService.list(
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getStatus, 1)
                        .or()
                        .eq(Order::getStatus, 4));
        BigDecimal totalRevenue = paidOrdersList.stream()
                .map(Order::getPayAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        stats.put("totalRevenue", totalRevenue);

        return Result.success(stats);
    }
}
