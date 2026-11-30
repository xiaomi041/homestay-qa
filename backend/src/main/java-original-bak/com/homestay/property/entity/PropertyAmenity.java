package com.homestay.property.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("property_amenity")
public class PropertyAmenity {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long propertyId;

    private String name;

    private String icon;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
