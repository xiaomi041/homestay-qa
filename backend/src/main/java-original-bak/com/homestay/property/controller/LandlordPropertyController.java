package com.homestay.property.controller;

import com.homestay.common.result.Result;
import com.homestay.property.dto.PropertyCreateRequest;
import com.homestay.property.entity.Property;
import com.homestay.property.service.PropertyService;
import com.homestay.user.entity.User;
import com.homestay.user.service.UserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/landlord")
@RequiredArgsConstructor
@Api(tags = "房东房源管理")
public class LandlordPropertyController {

    private final PropertyService propertyService;
    private final UserService userService;

    @GetMapping("/properties")
    @ApiOperation("我的房源列表")
    public Result<List<Property>> getMyProperties() {
        User current = userService.getCurrentUser();
        return Result.success(propertyService.getLandlordProperties(current.getId()));
    }

    @PostMapping("/properties")
    @ApiOperation("创建房源")
    public Result<Property> createProperty(@Validated @RequestBody PropertyCreateRequest request) {
        return Result.success(propertyService.createProperty(request));
    }

    @PutMapping("/properties/{id}")
    @ApiOperation("更新房源")
    public Result<Property> updateProperty(@PathVariable Long id, @Validated @RequestBody PropertyCreateRequest request) {
        return Result.success(propertyService.updateProperty(id, request));
    }

    @GetMapping("/properties/{id}")
    @ApiOperation("房源详情")
    public Result<Property> getProperty(@PathVariable Long id) {
        return Result.success(propertyService.getPropertyDetail(id));
    }

    @GetMapping("/properties/{id}/calendar")
    @ApiOperation("价格日历")
    public Result<Map<String, Object>> getCalendar(
            @PathVariable Long id,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        LocalDate start = startDate != null ? LocalDate.parse(startDate) : LocalDate.now();
        LocalDate end = endDate != null ? LocalDate.parse(endDate) : start.plusMonths(1);
        return Result.success(propertyService.getCalendar(id, start, end));
    }

    @PutMapping("/properties/{id}/calendar")
    @ApiOperation("更新价格/库存")
    public Result<Void> updateCalendar(
            @PathVariable Long id,
            @RequestParam String date,
            @RequestParam BigDecimal price,
            @RequestParam Integer stock) {
        propertyService.updateCalendar(id, LocalDate.parse(date), price, stock);
        return Result.success("更新成功");
    }
}
