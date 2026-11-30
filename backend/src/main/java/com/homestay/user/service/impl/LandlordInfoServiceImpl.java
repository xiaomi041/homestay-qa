package com.homestay.user.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.homestay.user.entity.LandlordInfo;
import com.homestay.user.mapper.LandlordInfoMapper;
import com.homestay.user.service.LandlordInfoService;
import org.springframework.stereotype.Service;

@Service
public class LandlordInfoServiceImpl extends ServiceImpl<LandlordInfoMapper, LandlordInfo> implements LandlordInfoService {
    private final LandlordInfoMapper landlordInfoMapper;

    public LandlordInfoServiceImpl(LandlordInfoMapper landlordInfoMapper) {
        this.landlordInfoMapper = landlordInfoMapper;
    }
}