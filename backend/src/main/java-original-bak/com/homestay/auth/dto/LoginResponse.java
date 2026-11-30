package com.homestay.auth.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ApiModel("登录响应")
public class LoginResponse {
    @ApiModelProperty("访问Token")
    private String token;

    @ApiModelProperty("Token类型")
    private String tokenType;

    @ApiModelProperty("过期时间(毫秒)")
    private Long expiresIn;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("用户名")
    private String username;

    @ApiModelProperty("角色 0-租客 1-房东 2-管理员")
    private Integer role;
}
