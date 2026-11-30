package com.homestay.order.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.time.LocalDate;

@Data
@ApiModel("创建订单请求")
public class OrderCreateRequest {
    @NotNull(message = "房源ID不能为空")
    @ApiModelProperty("房源ID")
    private Long propertyId;

    @NotNull(message = "入住日期不能为空")
    @ApiModelProperty("入住日期")
    private LocalDate checkInDate;

    @NotNull(message = "退房日期不能为空")
    @ApiModelProperty("退房日期")
    private LocalDate checkOutDate;

    @ApiModelProperty("入住人数")
    private Integer guestCount;

    @ApiModelProperty("备注")
    private String remark;
}
