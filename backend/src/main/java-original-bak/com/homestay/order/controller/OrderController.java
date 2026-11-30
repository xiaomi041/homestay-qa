package com.homestay.order.controller;

import com.homestay.common.result.Result;
import com.homestay.order.dto.OrderCreateRequest;
import com.homestay.order.entity.Order;
import com.homestay.order.service.OrderService;
import com.homestay.user.entity.User;
import com.homestay.user.service.UserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Api(tags = "用户订单管理")
public class OrderController {

    private final OrderService orderService;
    private final UserService userService;

    @PostMapping("/orders")
    @ApiOperation("创建订单(含Redis分布式锁防超卖)")
    public Result<Order> createOrder(@Validated @RequestBody OrderCreateRequest request) {
        return Result.success(orderService.createOrder(request));
    }

    @GetMapping("/orders")
    @ApiOperation("我的订单列表")
    public Result<List<Order>> getMyOrders(@RequestParam(required = false) Integer status) {
        User current = userService.getCurrentUser();
        return Result.success(orderService.getUserOrders(current.getId(), status));
    }

    @GetMapping("/orders/{id}")
    @ApiOperation("订单详情")
    public Result<Order> getOrderDetail(@PathVariable Long id) {
        return Result.success(orderService.getOrderDetail(id));
    }

    @PostMapping("/orders/{id}/pay")
    @ApiOperation("支付订单(模拟)")
    public Result<Order> payOrder(@PathVariable Long id) {
        return Result.success(orderService.payOrder(id));
    }

    @PostMapping("/orders/{id}/cancel")
    @ApiOperation("取消订单(含库存恢复)")
    public Result<Order> cancelOrder(@PathVariable Long id, @RequestParam(required = false) String reason) {
        return Result.success(orderService.cancelOrder(id, reason));
    }
}
