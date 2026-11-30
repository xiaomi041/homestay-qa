package com.homestay.property.controller;

import com.homestay.common.result.Result;
import com.homestay.property.dto.PropertySearchRequest;
import com.homestay.property.entity.Property;
import com.homestay.property.service.PropertyService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
@Api(tags = "公共房源查询")
public class PublicPropertyController {

    private final PropertyService propertyService;

    @GetMapping("/properties")
    @ApiOperation("搜索房源(分页)")
    public Result<Map<String, Object>> searchProperties(PropertySearchRequest request) {
        List<Property> list = propertyService.searchProperties(request);
        long total = propertyService.countProperties(request);
        Map<String, Object> result = new HashMap<>();
        result.put("records", list);
        result.put("total", total);
        result.put("page", request.getPage());
        result.put("size", request.getSize());
        return Result.success(result);
    }

    @GetMapping("/properties/hot")
    @ApiOperation("热门房源(Redis缓存)")
    public Result<List<Property>> getHotProperties() {
        return Result.success(propertyService.getHotProperties());
    }

    @GetMapping("/properties/{id}")
    @ApiOperation("房源详情")
    public Result<Property> getPropertyDetail(@PathVariable Long id) {
        return Result.success(propertyService.getPropertyDetail(id));
    }

    @GetMapping("/properties/{id}/calendar")
    @ApiOperation("房源价格日历")
    public Result<Map<String, Object>> getCalendar(
            @PathVariable Long id,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        LocalDate start = startDate != null ? LocalDate.parse(startDate) : LocalDate.now();
        LocalDate end = endDate != null ? LocalDate.parse(endDate) : start.plusMonths(1);
        return Result.success(propertyService.getCalendar(id, start, end));
    }

    @GetMapping("/properties/{id}/check-stock")
    @ApiOperation("检查库存")
    public Result<Boolean> checkStock(
            @PathVariable Long id,
            @RequestParam String checkIn,
            @RequestParam String checkOut) {
        return Result.success(propertyService.checkStock(id, LocalDate.parse(checkIn), LocalDate.parse(checkOut), null));
    }
}
