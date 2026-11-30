package com.homestay.review.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.homestay.review.entity.Review;

import java.util.List;

public interface ReviewService extends IService<Review> {
    Review createReview(Review review);
    List<Review> getPropertyReviews(Long propertyId);
    List<Review> getMyReviews(Long userId);
    boolean auditReview(Long reviewId, Integer status, String auditMsg, Long auditorId);
}
