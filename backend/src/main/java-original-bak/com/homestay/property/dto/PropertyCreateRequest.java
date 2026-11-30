package com.homestay.property.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

@Data
@ApiModel("创建房源请求")
public class PropertyCreateRequest {
    @NotBlank(message = "房源标题不能为空")
    @ApiModelProperty("房源标题")
    private String title;

    @ApiModelProperty("房源描述")
    private String description;

    @ApiModelProperty("省")
    private String province;

    @NotBlank(message = "城市不能为空")
    @ApiModelProperty("市")
    private String city;

    @ApiModelProperty("区/县")
    private String district;

    @ApiModelProperty("详细地址")
    private String addressDetail;

    @ApiModelProperty("经度")
    private BigDecimal lng;

    @ApiModelProperty("纬度")
    private BigDecimal lat;

    @ApiModelProperty("封面图URL")
    private String coverImage;

    @ApiModelProperty("房源图片JSON数组")
    private String images;

    @ApiModelProperty("房屋类型: 0-整套 1-单间 2-合住")
    private Integer propertyType;

    @NotNull(message = "最大入住人数不能为空")
    @ApiModelProperty("最大入住人数")
    private Integer maxGuests;

    @ApiModelProperty("卧室数")
    private Integer bedroomCount;

    @ApiModelProperty("床位数")
    private Integer bedCount;

    @ApiModelProperty("卫生间数")
    private Integer bathroomCount;

    @ApiModelProperty("面积(平米)")
    private BigDecimal squareMeters;

    @NotNull(message = "基础价格不能为空")
    @ApiModelProperty("基础价格(元/晚)")
    private BigDecimal basePrice;

    @ApiModelProperty("设施列表")
    private List<PropertyAmenityDto> amenities;
}
