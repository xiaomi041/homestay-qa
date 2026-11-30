package com.homestay.order.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.homestay.order.dto.OrderCreateRequest;
import com.homestay.order.dto.OrderVO;
import com.homestay.order.entity.Order;

import java.util.List;

public interface OrderService extends IService<Order> {
    Order createOrder(OrderCreateRequest request);
    Order payOrder(Long orderId);
    Order cancelOrder(Long orderId, String reason);
    Order getOrderDetail(Long orderId);
    List<Order> getUserOrders(Long userId, Integer status);
    List<Order> getLandlordOrders(Long landlordId, Integer status);
    List<Order> getAllOrders(Integer status);
}
