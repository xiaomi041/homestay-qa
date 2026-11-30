package com.homestay.property.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("property")
public class Property {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long landlordId;

    private String title;

    private String description;

    private String province;

    private String city;

    private String district;

    private String addressDetail;

    private BigDecimal lng;

    private BigDecimal lat;

    private String coverImage;

    private String images;

    private Integer propertyType;

    private Integer maxGuests;

    private Integer bedroomCount;

    private Integer bedCount;

    private Integer bathroomCount;

    private BigDecimal squareMeters;

    private BigDecimal basePrice;

    private Integer status;

    private String auditMsg;

    private LocalDateTime auditTime;

    private Long auditorId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
