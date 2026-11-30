package com.homestay.review.controller;

import com.homestay.common.result.Result;
import com.homestay.review.entity.Review;
import com.homestay.review.service.ReviewService;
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
@Api(tags = "评价管理")
public class ReviewController {

    private final ReviewService reviewService;
    private final UserService userService;

    @PostMapping("/reviews")
    @ApiOperation("创建评价")
    public Result<Review> createReview(@RequestBody Review review) {
        return Result.success(reviewService.createReview(review));
    }

    @GetMapping("/reviews")
    @ApiOperation("我的评价列表")
    public Result<List<Review>> getMyReviews() {
        User current = userService.getCurrentUser();
        return Result.success(reviewService.getMyReviews(current.getId()));
    }

    @GetMapping("/public/reviews/{propertyId}")
    @ApiOperation("房源评价列表(公开)")
    public Result<List<Review>> getPropertyReviews(@PathVariable Long propertyId) {
        return Result.success(reviewService.getPropertyReviews(propertyId));
    }
}
