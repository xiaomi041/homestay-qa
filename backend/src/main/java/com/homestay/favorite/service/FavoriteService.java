package com.homestay.favorite.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.homestay.favorite.entity.Favorite;

import java.util.List;

public interface FavoriteService extends IService<Favorite> {
    Favorite addFavorite(Long userId, Long propertyId);
    boolean removeFavorite(Long userId, Long propertyId);
    boolean isFavorited(Long userId, Long propertyId);
    List<Favorite> getUserFavorites(Long userId);
}
