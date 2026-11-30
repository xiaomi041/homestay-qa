package com.homestay.order.dto;

import com.homestay.order.entity.Order;
import com.homestay.property.entity.Property;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

@Data
@ApiModel("订单视图")
public class OrderVO {
    @ApiModelProperty("订单信息")
    private Order order;

    @ApiModelProperty("房源信息")
    private Property property;

    @ApiModelProperty("房东名称")
    private String landlordName;

    @ApiModelProperty("租客名称")
    private String tenantName;
}
