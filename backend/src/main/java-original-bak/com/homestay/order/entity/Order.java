package com.homestay.order.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("orders")
public class Order {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;

    private Long tenantId;

    private Long landlordId;

    private Long propertyId;

    private LocalDate checkInDate;

    private LocalDate checkOutDate;

    private Integer nights;

    private Integer guestCount;

    private BigDecimal totalPrice;

    private BigDecimal basePrice;

    private BigDecimal cleaningFee;

    private BigDecimal serviceFee;

    private BigDecimal discountAmount;

    private BigDecimal payAmount;

    private Integer status;

    private String cancelReason;

    private LocalDateTime cancelTime;

    private LocalDateTime payTime;

    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
