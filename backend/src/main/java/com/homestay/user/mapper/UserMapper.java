package com.homestay.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.homestay.user.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}
