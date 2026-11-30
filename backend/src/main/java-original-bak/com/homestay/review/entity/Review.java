package com.homestay.review.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("review")
public class Review {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;

    private Long tenantId;

    private Long propertyId;

    private Integer rating;

    private String content;

    private String images;

    private Integer isAnonymous;

    private Integer status;

    private String auditMsg;

    private LocalDateTime auditTime;

    private Long auditorId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
