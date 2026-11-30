package com.homestay.user.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("landlord_info")
public class LandlordInfo {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String idCard;

    private String realName;

    private Integer certStatus;

    private String certAuditMsg;

    private LocalDateTime certTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
