package com.homestay.property.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;

@Data
@ApiModel("房源搜索请求")
public class PropertySearchRequest {
    @ApiModelProperty("关键词(标题/描述)")
    private String keyword;

    @ApiModelProperty("城市")
    private String city;

    @ApiModelProperty("区/县")
    private String district;

    @ApiModelProperty("最低价格")
    private BigDecimal minPrice;

    @ApiModelProperty("最高价格")
    private BigDecimal maxPrice;

    @ApiModelProperty("房屋类型: 0-整套 1-单间 2-合住")
    private Integer propertyType;

    @ApiModelProperty("最大入住人数")
    private Integer maxGuests;

    @ApiModelProperty("卧室数")
    private Integer bedroomCount;

    @ApiModelProperty("页码")
    private Integer page = 1;

    @ApiModelProperty("每页条数")
    private Integer size = 10;

    @ApiModelProperty("排序字段: price/create_time")
    private String sortBy = "create_time";

    @ApiModelProperty("排序方向: asc/desc")
    private String sortDir = "desc";
}
