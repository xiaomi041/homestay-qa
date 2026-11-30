package com.homestay.property.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.homestay.property.dto.PropertyCreateRequest;
import com.homestay.property.dto.PropertySearchRequest;
import com.homestay.property.entity.PriceCalendar;
import com.homestay.property.entity.Property;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface PropertyService extends IService<Property> {
    Property createProperty(PropertyCreateRequest request);
    Property updateProperty(Long id, PropertyCreateRequest request);
    Property getPropertyDetail(Long id);
    List<Property> searchProperties(PropertySearchRequest request);
    long countProperties(PropertySearchRequest request);
    List<Property> getHotProperties();
    List<Property> getLandlordProperties(Long landlordId);
    boolean auditProperty(Long propertyId, Integer status, String auditMsg, Long auditorId);
    Map<String, Object> getCalendar(Long propertyId, LocalDate startDate, LocalDate endDate);
    boolean updateCalendar(Long propertyId, LocalDate date, java.math.BigDecimal price, Integer stock);
    boolean checkStock(Long propertyId, LocalDate checkIn, LocalDate checkOut, Integer bookingNights);
    boolean deductStock(Long propertyId, LocalDate checkIn, LocalDate checkOut);
    boolean restoreStock(Long propertyId, LocalDate checkIn, LocalDate checkOut);
}
