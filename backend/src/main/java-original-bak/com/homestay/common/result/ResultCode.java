package com.homestay.common.result;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ResultCode {
    SUCCESS(200, "操作成功"),
    FAILED(400, "操作失败"),
    UNAUTHORIZED(401, "未登录或token已过期"),
    FORBIDDEN(403, "权限不足"),
    NOT_FOUND(404, "资源不存在"),
    METHOD_NOT_ALLOWED(405, "请求方法不允许"),
    INTERNAL_ERROR(500, "服务器内部错误"),

    // Auth
    INVALID_CREDENTIALS(1001, "用户名或密码错误"),
    ACCOUNT_DISABLED(1002, "账号已被禁用"),
    USERNAME_EXISTS(1003, "用户名已存在"),
    TOKEN_EXPIRED(1004, "Token已过期"),
    INVALID_TOKEN(1005, "无效的Token"),

    // Property
    PROPERTY_NOT_FOUND(2001, "房源不存在"),
    PROPERTY_OFFLINE(2002, "房源已下架"),
    PROPERTY_NOT_AVAILABLE(2003, "房源不可预订"),
    PROPERTY_UNAUDITED(2004, "房源未审核通过"),

    // Order
    ORDER_NOT_FOUND(3001, "订单不存在"),
    ORDER_CANNOT_CANCEL(3002, "订单状态不允许取消"),
    ORDER_CANNOT_PAY(3003, "订单状态不允许支付"),
    STOCK_NOT_ENOUGH(3004, "所选日期库存不足"),
    PRICE_CHANGED(3005, "价格已变更请刷新"),
    ORDER_ALREADY_REVIEWED(3006, "该订单已有评价"),

    // Review
    REVIEW_NOT_FOUND(4001, "评价不存在"),

    // Favorite
    FAVORITE_EXISTS(5001, "已收藏该房源"),
    FAVORITE_NOT_FOUND(5002, "未收藏该房源"),

    // User
    USER_NOT_FOUND(6001, "用户不存在"),
    LANDLORD_NOT_AUTHED(6002, "未完成房东认证"),
    LANDLORD_AUTH_PENDING(6003, "房东认证审核中"),

    // Redis
    LOCK_FAILED(7001, "系统繁忙请稍后重试");

    private final int code;
    private final String message;
}
