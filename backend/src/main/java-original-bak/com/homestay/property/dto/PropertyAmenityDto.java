package com.homestay.property.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

@Data
@ApiModel("设施信息")
public class PropertyAmenityDto {
    @ApiModelProperty("设施名称")
    private String name;

    @ApiModelProperty("图标标识")
    private String icon;
}
