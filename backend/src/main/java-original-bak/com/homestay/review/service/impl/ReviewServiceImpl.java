package com.homestay.review.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.homestay.common.exception.BusinessException;
import com.homestay.common.result.ResultCode;
import com.homestay.order.entity.Order;
import com.homestay.order.mapper.OrderMapper;
import com.homestay.review.entity.Review;
import com.homestay.review.mapper.ReviewMapper;
import com.homestay.review.service.ReviewService;
import com.homestay.user.entity.User;
import com.homestay.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewServiceImpl extends ServiceImpl<ReviewMapper, Review> implements ReviewService {

    private final ReviewMapper reviewMapper;
    private final OrderMapper orderMapper;
    private final UserService userService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Review createReview(Review review) {
        User current = userService.getCurrentUser();

        // 校验订单
        Order order = orderMapper.selectById(review.getOrderId());
        if (order == null) {
            throw new BusinessException(ResultCode.ORDER_NOT_FOUND);
        }
        if (!order.getTenantId().equals(current.getId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能评价自己的订单");
        }
        if (order.getStatus() != 1) {
            throw new BusinessException("订单未完成支付，无法评价");
        }

        // 校验订单是否已有评价
        Review existing = reviewMapper.selectOne(
                new LambdaQueryWrapper<Review>().eq(Review::getOrderId, review.getOrderId()));
        if (existing != null) {
            throw new BusinessException(ResultCode.ORDER_ALREADY_REVIEWED);
        }

        review.setTenantId(current.getId());
        review.setPropertyId(order.getPropertyId());
        review.setStatus(0); // 待审核
        review.setCreateTime(LocalDateTime.now());
        review.setUpdateTime(LocalDateTime.now());
        reviewMapper.insert(review);

        log.info("创建评价: id={}, orderId={}, rating={}", review.getId(), review.getOrderId(), review.getRating());
        return review;
    }

    @Override
    public List<Review> getPropertyReviews(Long propertyId) {
        return reviewMapper.selectList(
                new LambdaQueryWrapper<Review>()
                        .eq(Review::getPropertyId, propertyId)
                        .eq(Review::getStatus, 1) // 只显示已通过
                        .orderByDesc(Review::getCreateTime));
    }

    @Override
    public List<Review> getMyReviews(Long userId) {
        return reviewMapper.selectList(
                new LambdaQueryWrapper<Review>()
                        .eq(Review::getTenantId, userId)
                        .orderByDesc(Review::getCreateTime));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean auditReview(Long reviewId, Integer status, String auditMsg, Long auditorId) {
        Review review = reviewMapper.selectById(reviewId);
        if (review == null) {
            throw new BusinessException(ResultCode.REVIEW_NOT_FOUND);
        }
        review.setStatus(status);
        review.setAuditMsg(auditMsg);
        review.setAuditTime(LocalDateTime.now());
        review.setAuditorId(auditorId);
        review.setUpdateTime(LocalDateTime.now());
        return reviewMapper.updateById(review) > 0;
    }
}
