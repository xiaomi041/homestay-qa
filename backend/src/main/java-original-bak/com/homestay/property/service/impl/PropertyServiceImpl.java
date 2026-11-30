package com.homestay.property.service.impl;

import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.homestay.common.exception.BusinessException;
import com.homestay.common.result.ResultCode;
import com.homestay.property.dto.PropertyCreateRequest;
import com.homestay.property.dto.PropertySearchRequest;
import com.homestay.property.entity.PriceCalendar;
import com.homestay.property.entity.Property;
import com.homestay.property.entity.PropertyAmenity;
import com.homestay.property.mapper.PriceCalendarMapper;
import com.homestay.property.mapper.PropertyAmenityMapper;
import com.homestay.property.mapper.PropertyMapper;
import com.homestay.property.service.PropertyService;
import com.homestay.user.entity.User;
import com.homestay.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PropertyServiceImpl extends ServiceImpl<PropertyMapper, Property> implements PropertyService {

    private final PropertyMapper propertyMapper;
    private final PropertyAmenityMapper amenityMapper;
    private final PriceCalendarMapper calendarMapper;
    private final UserService userService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Property createProperty(PropertyCreateRequest request) {
        User current = userService.getCurrentUser();

        Property property = new Property();
        property.setLandlordId(current.getId());
        property.setTitle(request.getTitle());
        property.setDescription(request.getDescription());
        property.setProvince(request.getProvince());
        property.setCity(request.getCity());
        property.setDistrict(request.getDistrict());
        property.setAddressDetail(request.getAddressDetail());
        property.setLng(request.getLng());
        property.setLat(request.getLat());
        property.setCoverImage(request.getCoverImage());
        property.setImages(request.getImages());
        property.setPropertyType(request.getPropertyType());
        property.setMaxGuests(request.getMaxGuests());
        property.setBedroomCount(request.getBedroomCount());
        property.setBedCount(request.getBedCount());
        property.setBathroomCount(request.getBathroomCount());
        property.setSquareMeters(request.getSquareMeters());
        property.setBasePrice(request.getBasePrice());
        property.setStatus(0); // 待审核
        property.setCreateTime(LocalDateTime.now());
        property.setUpdateTime(LocalDateTime.now());
        propertyMapper.insert(property);

        // 保存设施
        if (request.getAmenities() != null) {
            for (var dto : request.getAmenities()) {
                PropertyAmenity amenity = new PropertyAmenity();
                amenity.setPropertyId(property.getId());
                amenity.setName(dto.getName());
                amenity.setIcon(dto.getIcon());
                amenityMapper.insert(amenity);
            }
        }

        log.info("创建房源: id={}, title={}", property.getId(), property.getTitle());
        return property;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = "property", key = "#id")
    public Property updateProperty(Long id, PropertyCreateRequest request) {
        Property property = propertyMapper.selectById(id);
        if (property == null) {
            throw new BusinessException(ResultCode.PROPERTY_NOT_FOUND);
        }
        User current = userService.getCurrentUser();
        if (!property.getLandlordId().equals(current.getId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能修改自己的房源");
        }

        property.setTitle(request.getTitle());
        property.setDescription(request.getDescription());
        property.setProvince(request.getProvince());
        property.setCity(request.getCity());
        property.setDistrict(request.getDistrict());
        property.setAddressDetail(request.getAddressDetail());
        property.setLng(request.getLng());
        property.setLat(request.getLat());
        property.setCoverImage(request.getCoverImage());
        property.setImages(request.getImages());
        property.setPropertyType(request.getPropertyType());
        property.setMaxGuests(request.getMaxGuests());
        property.setBedroomCount(request.getBedroomCount());
        property.setBedCount(request.getBedCount());
        property.setBathroomCount(request.getBathroomCount());
        property.setSquareMeters(request.getSquareMeters());
        property.setBasePrice(request.getBasePrice());
        property.setStatus(0); // 重新审核
        property.setUpdateTime(LocalDateTime.now());
        propertyMapper.updateById(property);

        // 删除旧设施重建
        amenityMapper.delete(new LambdaQueryWrapper<PropertyAmenity>().eq(PropertyAmenity::getPropertyId, id));
        if (request.getAmenities() != null) {
            for (var dto : request.getAmenities()) {
                PropertyAmenity amenity = new PropertyAmenity();
                amenity.setPropertyId(id);
                amenity.setName(dto.getName());
                amenity.setIcon(dto.getIcon());
                amenityMapper.insert(amenity);
            }
        }

        return property;
    }

    @Override
    public Property getPropertyDetail(Long id) {
        Property property = propertyMapper.selectById(id);
        if (property == null) {
            throw new BusinessException(ResultCode.PROPERTY_NOT_FOUND);
        }
        return property;
    }

    @Override
    public List<Property> searchProperties(PropertySearchRequest request) {
        LambdaQueryWrapper<Property> wrapper = buildSearchWrapper(request);
        wrapper.eq(Property::getStatus, 1); // 只查询已上架

        if (StringUtils.isNotBlank(request.getSortBy())) {
            boolean asc = "asc".equalsIgnoreCase(request.getSortDir());
            if ("price".equals(request.getSortBy())) {
                wrapper.orderBy(true, asc, Property::getBasePrice);
            } else {
                wrapper.orderBy(true, asc, Property::getCreateTime);
            }
        } else {
            wrapper.orderByDesc(Property::getCreateTime);
        }

        IPage<Property> page = new Page<>(request.getPage(), request.getSize());
        return propertyMapper.selectPage(page, wrapper).getRecords();
    }

    @Override
    public long countProperties(PropertySearchRequest request) {
        LambdaQueryWrapper<Property> wrapper = buildSearchWrapper(request);
        wrapper.eq(Property::getStatus, 1);
        return propertyMapper.selectCount(wrapper);
    }

    private LambdaQueryWrapper<Property> buildSearchWrapper(PropertySearchRequest request) {
        LambdaQueryWrapper<Property> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.isNotBlank(request.getKeyword())) {
            wrapper.and(w -> w.like(Property::getTitle, request.getKeyword())
                    .or().like(Property::getDescription, request.getKeyword()));
        }
        if (StringUtils.isNotBlank(request.getCity())) {
            wrapper.eq(Property::getCity, request.getCity());
        }
        if (StringUtils.isNotBlank(request.getDistrict())) {
            wrapper.eq(Property::getDistrict, request.getDistrict());
        }
        if (request.getMinPrice() != null) {
            wrapper.ge(Property::getBasePrice, request.getMinPrice());
        }
        if (request.getMaxPrice() != null) {
            wrapper.le(Property::getBasePrice, request.getMaxPrice());
        }
        if (request.getPropertyType() != null) {
            wrapper.eq(Property::getPropertyType, request.getPropertyType());
        }
        if (request.getMaxGuests() != null) {
            wrapper.ge(Property::getMaxGuests, request.getMaxGuests());
        }
        if (request.getBedroomCount() != null) {
            wrapper.ge(Property::getBedroomCount, request.getBedroomCount());
        }
        return wrapper;
    }

    @Override
    @Cacheable(value = "hotProperties", unless = "#result == null || #result.isEmpty()")
    public List<Property> getHotProperties() {
        LambdaQueryWrapper<Property> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Property::getStatus, 1)
                .orderByDesc(Property::getCreateTime)
                .last("LIMIT 10");
        return propertyMapper.selectList(wrapper);
    }

    @Override
    public List<Property> getLandlordProperties(Long landlordId) {
        LambdaQueryWrapper<Property> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Property::getLandlordId, landlordId)
                .orderByDesc(Property::getCreateTime);
        return propertyMapper.selectList(wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean auditProperty(Long propertyId, Integer status, String auditMsg, Long auditorId) {
        Property property = propertyMapper.selectById(propertyId);
        if (property == null) {
            throw new BusinessException(ResultCode.PROPERTY_NOT_FOUND);
        }
        property.setStatus(status);
        property.setAuditMsg(auditMsg);
        property.setAuditTime(LocalDateTime.now());
        property.setAuditorId(auditorId);
        property.setUpdateTime(LocalDateTime.now());
        return propertyMapper.updateById(property) > 0;
    }

    @Override
    public Map<String, Object> getCalendar(Long propertyId, LocalDate startDate, LocalDate endDate) {
        Property property = propertyMapper.selectById(propertyId);
        if (property == null) {
            throw new BusinessException(ResultCode.PROPERTY_NOT_FOUND);
        }

        List<PriceCalendar> records = calendarMapper.selectList(
                new LambdaQueryWrapper<PriceCalendar>()
                        .eq(PriceCalendar::getPropertyId, propertyId)
                        .between(PriceCalendar::getDate, startDate, endDate));

        Map<LocalDate, PriceCalendar> map = records.stream()
                .collect(Collectors.toMap(PriceCalendar::getDate, r -> r));

        List<Map<String, Object>> calendarList = new ArrayList<>();
        LocalDate cursor = startDate;
        while (!cursor.isAfter(endDate)) {
            Map<String, Object> day = new HashMap<>();
            day.put("date", cursor.toString());
            PriceCalendar record = map.get(cursor);
            if (record != null) {
                day.put("price", record.getPrice());
                day.put("stock", record.getStock());
            } else {
                day.put("price", property.getBasePrice());
                day.put("stock", 10);
            }
            calendarList.add(day);
            cursor = cursor.plusDays(1);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("propertyId", propertyId);
        result.put("basePrice", property.getBasePrice());
        result.put("calendar", calendarList);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateCalendar(Long propertyId, LocalDate date, BigDecimal price, Integer stock) {
        PriceCalendar existing = calendarMapper.selectOne(
                new LambdaQueryWrapper<PriceCalendar>()
                        .eq(PriceCalendar::getPropertyId, propertyId)
                        .eq(PriceCalendar::getDate, date));
        if (existing != null) {
            existing.setPrice(price);
            existing.setStock(stock);
            existing.setUpdateTime(LocalDateTime.now());
            return calendarMapper.updateById(existing) > 0;
        } else {
            PriceCalendar pc = new PriceCalendar();
            pc.setPropertyId(propertyId);
            pc.setDate(date);
            pc.setPrice(price);
            pc.setStock(stock);
            pc.setCreateTime(LocalDateTime.now());
            pc.setUpdateTime(LocalDateTime.now());
            return calendarMapper.insert(pc) > 0;
        }
    }

    @Override
    public boolean checkStock(Long propertyId, LocalDate checkIn, LocalDate checkOut, Integer bookingNights) {
        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        if (bookingNights != null && bookingNights != nights) {
            throw new BusinessException("入住天数与日期范围不匹配");
        }

        List<PriceCalendar> records = calendarMapper.selectList(
                new LambdaQueryWrapper<PriceCalendar>()
                        .eq(PriceCalendar::getPropertyId, propertyId)
                        .between(PriceCalendar::getDate, checkIn, checkOut.minusDays(1)));

        // 未设置价格日历的日期按默认库存10处理
        Set<LocalDate> configuredDates = records.stream()
                .map(PriceCalendar::getDate).collect(Collectors.toSet());

        LocalDate cursor = checkIn;
        while (cursor.isBefore(checkOut)) {
            PriceCalendar record = null;
            for (PriceCalendar r : records) {
                if (r.getDate().equals(cursor)) {
                    record = r;
                    break;
                }
            }
            int stock = record != null ? record.getStock() : 10;
            if (stock <= 0) {
                log.warn("库存不足: propertyId={}, date={}, stock={}", propertyId, cursor, stock);
                return false;
            }
            cursor = cursor.plusDays(1);
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deductStock(Long propertyId, LocalDate checkIn, LocalDate checkOut) {
        LocalDate cursor = checkIn;
        while (cursor.isBefore(checkOut)) {
            PriceCalendar existing = calendarMapper.selectOne(
                    new LambdaQueryWrapper<PriceCalendar>()
                            .eq(PriceCalendar::getPropertyId, propertyId)
                            .eq(PriceCalendar::getDate, cursor));
            if (existing != null) {
                if (existing.getStock() <= 0) {
                    throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH, cursor.toString() + " 库存不足");
                }
                existing.setStock(existing.getStock() - 1);
                existing.setUpdateTime(LocalDateTime.now());
                calendarMapper.updateById(existing);
            } else {
                // 没有记录则创建,默认库存-1
                PriceCalendar pc = new PriceCalendar();
                pc.setPropertyId(propertyId);
                pc.setDate(cursor);
                pc.setStock(9);
                pc.setCreateTime(LocalDateTime.now());
                pc.setUpdateTime(LocalDateTime.now());
                calendarMapper.insert(pc);
            }
            cursor = cursor.plusDays(1);
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean restoreStock(Long propertyId, LocalDate checkIn, LocalDate checkOut) {
        LocalDate cursor = checkIn;
        while (cursor.isBefore(checkOut)) {
            PriceCalendar existing = calendarMapper.selectOne(
                    new LambdaQueryWrapper<PriceCalendar>()
                            .eq(PriceCalendar::getPropertyId, propertyId)
                            .eq(PriceCalendar::getDate, cursor));
            if (existing != null) {
                existing.setStock(existing.getStock() + 1);
                existing.setUpdateTime(LocalDateTime.now());
                calendarMapper.updateById(existing);
            }
            cursor = cursor.plusDays(1);
        }
        return true;
    }
}
