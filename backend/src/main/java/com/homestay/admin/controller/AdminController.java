package com.homestay.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.homestay.admin.dto.LandlordAuditRequest;
import com.homestay.common.result.Result;
import com.homestay.log.entity.OperationLog;
import com.homestay.log.mapper.OperationLogMapper;
import com.homestay.order.entity.Order;
import com.homestay.order.service.OrderService;
import com.homestay.property.entity.Property;
import com.homestay.property.service.PropertyService;
import com.homestay.review.entity.Review;
import com.homestay.review.service.ReviewService;
import com.homestay.user.entity.LandlordInfo;
import com.homestay.user.entity.User;
import com.homestay.user.service.LandlordInfoService;
import com.homestay.user.service.UserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@Api(tags = "管理员管理")
public class AdminController {

    private final PropertyService propertyService;
    private final ReviewService reviewService;
    private final UserService userService;
    private final OrderService orderService;
    private final LandlordInfoService landlordInfoService;
    private final OperationLogMapper operationLogMapper;

    public AdminController(PropertyService propertyService, ReviewService reviewService,
                           UserService userService, OrderService orderService,
                           LandlordInfoService landlordInfoService,
                           OperationLogMapper operationLogMapper) {
        this.propertyService = propertyService;
        this.reviewService = reviewService;
        this.userService = userService;
        this.orderService = orderService;
        this.landlordInfoService = landlordInfoService;
        this.operationLogMapper = operationLogMapper;
    }

    // ========== 统计 ==========

    @GetMapping("/stats")
    @ApiOperation("数据统计")
    public Result<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();

        long totalUsers = userService.count();
        long totalTenants = userService.count(new LambdaQueryWrapper<User>().eq(User::getRole, 0));
        long totalLandlords = userService.count(new LambdaQueryWrapper<User>().eq(User::getRole, 1));
        stats.put("totalUsers", totalUsers);
        stats.put("totalTenants", totalTenants);
        stats.put("totalLandlords", totalLandlords);

        long totalProperties = propertyService.count();
        long pendingProperties = propertyService.count(
                new LambdaQueryWrapper<Property>().eq(Property::getStatus, 0));
        long onlineProperties = propertyService.count(
                new LambdaQueryWrapper<Property>().eq(Property::getStatus, 1));
        stats.put("totalProperties", totalProperties);
        stats.put("pendingProperties", pendingProperties);
        stats.put("onlineProperties", onlineProperties);

        long totalOrders = orderService.count();
        long paidOrders = orderService.count(
                new LambdaQueryWrapper<Order>().eq(Order::getStatus, 1));
        long cancelledOrders = orderService.count(
                new LambdaQueryWrapper<Order>().eq(Order::getStatus, 3));
        stats.put("totalOrders", totalOrders);
        stats.put("paidOrders", paidOrders);
        stats.put("cancelledOrders", cancelledOrders);

        long totalReviews = reviewService.count();
        long pendingReviews = reviewService.count(
                new LambdaQueryWrapper<Review>().eq(Review::getStatus, 0));
        stats.put("totalReviews", totalReviews);
        stats.put("pendingReviews", pendingReviews);

        long pendingLandlordCerts = landlordInfoService.count(
                new LambdaQueryWrapper<LandlordInfo>().eq(LandlordInfo::getCertStatus, 1));
        stats.put("pendingLandlordCerts", pendingLandlordCerts);

        List<Order> paidOrdersList = orderService.list(
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getStatus, 1)
                        .or()
                        .eq(Order::getStatus, 4));
        BigDecimal totalRevenue = paidOrdersList.stream()
                .map(Order::getPayAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        stats.put("totalRevenue", totalRevenue);

        return Result.success(stats);
    }

    // ========== 房源管理 ==========

    @GetMapping("/properties")
    @ApiOperation("房源列表(分页)")
    public Result<Map<String, Object>> getProperties(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword) {
        LambdaQueryWrapper<Property> wrapper = new LambdaQueryWrapper<Property>()
                .orderByDesc(Property::getCreateTime);
        if (status != null) {
            wrapper.eq(Property::getStatus, status);
        }
        if (StringUtils.isNotBlank(keyword)) {
            wrapper.like(Property::getTitle, keyword);
        }
        IPage<Property> pageResult = propertyService.page(new Page<>(page, pageSize), wrapper);
        Map<String, Object> result = new HashMap<>();
        result.put("list", pageResult.getRecords());
        result.put("total", pageResult.getTotal());
        return Result.success(result);
    }

    @PutMapping("/properties/{id}/audit")
    @ApiOperation("审核房源")
    public Result<Void> auditProperty(
            @PathVariable Long id,
            @RequestParam Integer status,
            @RequestParam(required = false) String auditMsg) {
        User admin = userService.getCurrentUser();
        propertyService.auditProperty(id, status, auditMsg, admin.getId());
        return Result.success(status == 1 ? "房源审核通过" : "房源审核驳回");
    }

    // ========== 评价管理 ==========

    @GetMapping("/reviews")
    @ApiOperation("评价列表(分页)")
    public Result<Map<String, Object>> getReviews(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<Review>()
                .orderByDesc(Review::getCreateTime);
        if (status != null) {
            wrapper.eq(Review::getStatus, status);
        }
        IPage<Review> pageResult = reviewService.page(new Page<>(page, pageSize), wrapper);
        Map<String, Object> result = new HashMap<>();
        result.put("list", pageResult.getRecords());
        result.put("total", pageResult.getTotal());
        return Result.success(result);
    }

    @PutMapping("/reviews/{id}/audit")
    @ApiOperation("审核评价")
    public Result<Void> auditReview(
            @PathVariable Long id,
            @RequestParam Integer status,
            @RequestParam(required = false) String auditMsg) {
        User admin = userService.getCurrentUser();
        reviewService.auditReview(id, status, auditMsg, admin.getId());
        return Result.success(status == 1 ? "评价审核通过" : "评价审核驳回");
    }

    // ========== 用户管理 ==========

    @GetMapping("/users")
    @ApiOperation("用户列表(分页)")
    public Result<Map<String, Object>> getUsers(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Integer role,
            @RequestParam(required = false) String keyword) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .orderByDesc(User::getCreateTime);
        if (role != null) {
            wrapper.eq(User::getRole, role);
        }
        if (StringUtils.isNotBlank(keyword)) {
            wrapper.and(w -> w.like(User::getUsername, keyword)
                    .or().like(User::getRealName, keyword)
                    .or().like(User::getPhone, keyword));
        }
        IPage<User> pageResult = userService.page(new Page<>(page, pageSize), wrapper);
        pageResult.getRecords().forEach(u -> u.setPassword(null));
        Map<String, Object> result = new HashMap<>();
        result.put("list", pageResult.getRecords());
        result.put("total", pageResult.getTotal());
        return Result.success(result);
    }

    @PutMapping("/users/{id}/role")
    @ApiOperation("修改用户角色")
    public Result<Void> updateUserRole(@PathVariable Long id, @RequestParam Integer role) {
        User user = userService.getById(id);
        if (user == null) {
            return Result.failed("用户不存在");
        }
        user.setRole(role);
        userService.updateById(user);
        return Result.success("角色更新成功");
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

    @DeleteMapping("/users/{id}")
    @ApiOperation("删除用户")
    public Result<Void> deleteUser(@PathVariable Long id) {
        if (!userService.removeById(id)) {
            return Result.failed("删除失败");
        }
        return Result.success("用户已删除");
    }

    // ========== 订单管理 ==========

    @GetMapping("/orders")
    @ApiOperation("订单列表(分页)")
    public Result<Map<String, Object>> getOrders(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Integer status) {
        List<Order> allOrders = orderService.getAllOrders(status);
        int total = allOrders.size();
        int fromIndex = (page - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, total);
        List<Order> pageList = fromIndex >= total ? new ArrayList<>() : allOrders.subList(fromIndex, toIndex);
        Map<String, Object> result = new HashMap<>();
        result.put("list", pageList);
        result.put("total", (long) total);
        return Result.success(result);
    }

    // ========== 房东认证管理 ==========

    @GetMapping("/landlord/audits")
    @ApiOperation("房东认证列表(分页)")
    public Result<Map<String, Object>> getLandlordAudits(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Integer certStatus) {
        LambdaQueryWrapper<LandlordInfo> wrapper = new LambdaQueryWrapper<LandlordInfo>()
                .orderByDesc(LandlordInfo::getCreateTime);
        if (certStatus != null) {
            wrapper.eq(LandlordInfo::getCertStatus, certStatus);
        }
        IPage<LandlordInfo> pageResult = landlordInfoService.page(new Page<>(page, pageSize), wrapper);
        Map<String, Object> result = new HashMap<>();
        result.put("list", pageResult.getRecords());
        result.put("total", pageResult.getTotal());
        return Result.success(result);
    }

    @PutMapping("/landlord/{id}/audit")
    @ApiOperation("审核房东认证")
    public Result<Void> auditLandlord(
            @PathVariable Long id,
            @RequestBody LandlordAuditRequest request) {
        LandlordInfo info = landlordInfoService.getById(id);
        if (info == null) {
            return Result.failed("认证记录不存在");
        }
        info.setCertStatus(request.getCertStatus());
        info.setCertAuditMsg(request.getAuditMsg());
        info.setCertTime(LocalDateTime.now());
        landlordInfoService.updateById(info);
        return Result.success(request.getCertStatus() == 2 ? "房东认证已通过" : "房东认证已驳回");
    }

    // ========== 操作日志 ==========

    @GetMapping("/operation-logs")
    @ApiOperation("操作日志列表(分页)")
    public Result<Map<String, Object>> getOperationLogs(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<OperationLog>()
                .orderByDesc(OperationLog::getCreateTime);
        if (StringUtils.isNotBlank(module)) {
            wrapper.eq(OperationLog::getModule, module);
        }
        if (StringUtils.isNotBlank(startDate)) {
            wrapper.ge(OperationLog::getCreateTime, startDate + " 00:00:00");
        }
        if (StringUtils.isNotBlank(endDate)) {
            wrapper.le(OperationLog::getCreateTime, endDate + " 23:59:59");
        }
        IPage<OperationLog> pageResult = operationLogMapper.selectPage(new Page<>(page, pageSize), wrapper);

        List<Map<String, Object>> enrichedList = pageResult.getRecords().stream().map(log -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", log.getId());
            item.put("operatorId", log.getOperatorId());
            item.put("module", log.getModule());
            item.put("action", log.getAction());
            item.put("targetId", log.getTargetId());
            item.put("detail", log.getDetail());
            item.put("ip", log.getIp());
            item.put("createTime", log.getCreateTime());
            User operator = userService.getById(log.getOperatorId());
            item.put("operatorName", operator != null ? operator.getUsername() : String.valueOf(log.getOperatorId()));
            return item;
        }).collect(Collectors.toList());

        Map<String, Object> result = new HashMap<>();
        result.put("list", enrichedList);
        result.put("total", pageResult.getTotal());
        return Result.success(result);
    }
}