package com.homestay.order.service.impl;

import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.homestay.common.exception.BusinessException;
import com.homestay.common.result.ResultCode;
import com.homestay.order.dto.OrderCreateRequest;
import com.homestay.order.entity.Order;
import com.homestay.order.entity.OrderItem;
import com.homestay.order.entity.PaymentRecord;
import com.homestay.order.mapper.OrderItemMapper;
import com.homestay.order.mapper.OrderMapper;
import com.homestay.order.mapper.PaymentRecordMapper;
import com.homestay.order.service.OrderService;
import com.homestay.property.entity.Property;
import com.homestay.property.entity.PriceCalendar;
import com.homestay.property.mapper.PriceCalendarMapper;
import com.homestay.property.service.PropertyService;
import com.homestay.user.entity.User;
import com.homestay.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements OrderService {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final PaymentRecordMapper paymentRecordMapper;
    private final PropertyService propertyService;
    private final PriceCalendarMapper calendarMapper;
    private final UserService userService;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String ORDER_LOCK_PREFIX = "homestay:order:lock:";
    private static final String ORDER_NO_PREFIX = "ORD";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Order createOrder(OrderCreateRequest request) {
        User current = userService.getCurrentUser();
        Property property = propertyService.getPropertyDetail(request.getPropertyId());

        if (property.getStatus() != 1) {
            throw new BusinessException(ResultCode.PROPERTY_NOT_AVAILABLE);
        }

        // Redis分布式锁防超卖
        String lockKey = ORDER_LOCK_PREFIX + request.getPropertyId();
        String lockValue = UUID.randomUUID().toString();
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, lockValue, 10, TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(locked)) {
            throw new BusinessException(ResultCode.LOCK_FAILED);
        }

        try {
            // 校验库存
            long nights = ChronoUnit.DAYS.between(request.getCheckInDate(), request.getCheckOutDate());
            if (nights <= 0) {
                throw new BusinessException("退房日期必须大于入住日期");
            }

            if (!propertyService.checkStock(request.getPropertyId(), request.getCheckInDate(), request.getCheckOutDate(), (int) nights)) {
                throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH);
            }

            // 计算价格
            BigDecimal totalPrice = BigDecimal.ZERO;
            List<Map<String, Object>> priceDetails = new ArrayList<>();

            LocalDate cursor = request.getCheckInDate();
            while (cursor.isBefore(request.getCheckOutDate())) {
                PriceCalendar pc = calendarMapper.selectOne(
                        new LambdaQueryWrapper<PriceCalendar>()
                                .eq(PriceCalendar::getPropertyId, request.getPropertyId())
                                .eq(PriceCalendar::getDate, cursor));
                BigDecimal dayPrice = pc != null ? pc.getPrice() : property.getBasePrice();
                totalPrice = totalPrice.add(dayPrice);

                Map<String, Object> detail = new HashMap<>();
                detail.put("date", cursor.toString());
                detail.put("price", dayPrice);
                priceDetails.add(detail);
                cursor = cursor.plusDays(1);
            }

            // 生成订单号
            String orderNo = generateOrderNo();

            // 创建订单
            Order order = new Order();
            order.setOrderNo(orderNo);
            order.setTenantId(current.getId());
            order.setLandlordId(property.getLandlordId());
            order.setPropertyId(request.getPropertyId());
            order.setCheckInDate(request.getCheckInDate());
            order.setCheckOutDate(request.getCheckOutDate());
            order.setNights((int) nights);
            order.setGuestCount(request.getGuestCount() != null ? request.getGuestCount() : 1);
            order.setTotalPrice(totalPrice);
            order.setBasePrice(property.getBasePrice());
            order.setCleaningFee(BigDecimal.ZERO);
            order.setServiceFee(BigDecimal.ZERO);
            order.setDiscountAmount(BigDecimal.ZERO);
            order.setPayAmount(totalPrice);
            order.setStatus(0); // 待支付
            order.setRemark(request.getRemark());
            order.setCreateTime(LocalDateTime.now());
            order.setUpdateTime(LocalDateTime.now());
            orderMapper.insert(order);

            // 创建订单明细
            for (Map<String, Object> detail : priceDetails) {
                OrderItem item = new OrderItem();
                item.setOrderId(order.getId());
                item.setDate(LocalDate.parse((String) detail.get("date")));
                item.setPrice((BigDecimal) detail.get("price"));
                orderItemMapper.insert(item);
            }

            // 扣减库存
            propertyService.deductStock(request.getPropertyId(), request.getCheckInDate(), request.getCheckOutDate());

            log.info("创建订单: orderNo={}, tenantId={}, propertyId={}, amount={}",
                    orderNo, current.getId(), request.getPropertyId(), totalPrice);
            return order;
        } finally {
            // 释放锁
            String val = (String) redisTemplate.opsForValue().get(lockKey);
            if (lockValue.equals(val)) {
                redisTemplate.delete(lockKey);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Order payOrder(Long orderId) {
        User current = userService.getCurrentUser();
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(ResultCode.ORDER_NOT_FOUND);
        }
        if (!order.getTenantId().equals(current.getId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能支付自己的订单");
        }
        if (order.getStatus() != 0) {
            throw new BusinessException(ResultCode.ORDER_CANNOT_PAY);
        }

        // 模拟支付
        order.setStatus(1); // 已支付
        order.setPayTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);

        // 创建支付记录
        PaymentRecord record = new PaymentRecord();
        record.setOrderId(orderId);
        record.setPayNo("PAY" + generateOrderNo());
        record.setPayAmount(order.getPayAmount());
        record.setPayMethod(0); // 模拟支付
        record.setPayStatus(1); // 支付成功
        record.setPayTime(LocalDateTime.now());
        record.setCreateTime(LocalDateTime.now());
        record.setUpdateTime(LocalDateTime.now());
        paymentRecordMapper.insert(record);

        log.info("订单支付成功: orderId={}, orderNo={}, amount={}", orderId, order.getOrderNo(), order.getPayAmount());
        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Order cancelOrder(Long orderId, String reason) {
        User current = userService.getCurrentUser();
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(ResultCode.ORDER_NOT_FOUND);
        }
        if (!order.getTenantId().equals(current.getId()) && !order.getLandlordId().equals(current.getId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权取消该订单");
        }
        if (order.getStatus() != 0 && order.getStatus() != 1) {
            throw new BusinessException(ResultCode.ORDER_CANNOT_CANCEL);
        }

        order.setStatus(3); // 已取消
        order.setCancelReason(reason);
        order.setCancelTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(order);

        // 恢复库存
        propertyService.restoreStock(order.getPropertyId(), order.getCheckInDate(), order.getCheckOutDate());

        log.info("取消订单: orderId={}, orderNo={}, reason={}", orderId, order.getOrderNo(), reason);
        return order;
    }

    @Override
    public Order getOrderDetail(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException(ResultCode.ORDER_NOT_FOUND);
        }
        return order;
    }

    @Override
    public List<Order> getUserOrders(Long userId, Integer status) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<Order>()
                .eq(Order::getTenantId, userId)
                .orderByDesc(Order::getCreateTime);
        if (status != null) {
            wrapper.eq(Order::getStatus, status);
        }
        return orderMapper.selectList(wrapper);
    }

    @Override
    public List<Order> getLandlordOrders(Long landlordId, Integer status) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<Order>()
                .eq(Order::getLandlordId, landlordId)
                .orderByDesc(Order::getCreateTime);
        if (status != null) {
            wrapper.eq(Order::getStatus, status);
        }
        return orderMapper.selectList(wrapper);
    }

    @Override
    public List<Order> getAllOrders(Integer status) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<Order>()
                .orderByDesc(Order::getCreateTime);
        if (status != null) {
            wrapper.eq(Order::getStatus, status);
        }
        return orderMapper.selectList(wrapper);
    }

    private synchronized String generateOrderNo() {
        String datePart = LocalDate.now().format(DATE_FORMAT);
        String randomPart = String.format("%04d", new Random().nextInt(10000));
        return ORDER_NO_PREFIX + datePart + randomPart;
    }
}
