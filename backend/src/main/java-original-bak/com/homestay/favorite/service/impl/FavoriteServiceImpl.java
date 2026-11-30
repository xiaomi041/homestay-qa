package com.homestay.favorite.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.homestay.common.exception.BusinessException;
import com.homestay.common.result.ResultCode;
import com.homestay.favorite.entity.Favorite;
import com.homestay.favorite.mapper.FavoriteMapper;
import com.homestay.favorite.service.FavoriteService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class FavoriteServiceImpl extends ServiceImpl<FavoriteMapper, Favorite> implements FavoriteService {

    private final FavoriteMapper favoriteMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Favorite addFavorite(Long userId, Long propertyId) {
        Favorite existing = favoriteMapper.selectOne(
                new LambdaQueryWrapper<Favorite>()
                        .eq(Favorite::getUserId, userId)
                        .eq(Favorite::getPropertyId, propertyId));
        if (existing != null) {
            throw new BusinessException(ResultCode.FAVORITE_EXISTS);
        }

        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setPropertyId(propertyId);
        favorite.setCreateTime(LocalDateTime.now());
        favoriteMapper.insert(favorite);

        log.info("收藏房源: userId={}, propertyId={}", userId, propertyId);
        return favorite;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean removeFavorite(Long userId, Long propertyId) {
        int deleted = favoriteMapper.delete(
                new LambdaQueryWrapper<Favorite>()
                        .eq(Favorite::getUserId, userId)
                        .eq(Favorite::getPropertyId, propertyId));
        if (deleted == 0) {
            throw new BusinessException(ResultCode.FAVORITE_NOT_FOUND);
        }
        log.info("取消收藏: userId={}, propertyId={}", userId, propertyId);
        return true;
    }

    @Override
    public boolean isFavorited(Long userId, Long propertyId) {
        return favoriteMapper.selectCount(
                new LambdaQueryWrapper<Favorite>()
                        .eq(Favorite::getUserId, userId)
                        .eq(Favorite::getPropertyId, propertyId)) > 0;
    }

    @Override
    public List<Favorite> getUserFavorites(Long userId) {
        return favoriteMapper.selectList(
                new LambdaQueryWrapper<Favorite>()
                        .eq(Favorite::getUserId, userId)
                        .orderByDesc(Favorite::getCreateTime));
    }
}
