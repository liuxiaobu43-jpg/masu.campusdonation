package com.masu.campusdonation.dto;

import lombok.Data;

import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

/**
 * 更新个人信息请求
 */
@Data
public class UpdateProfileRequest {

    @Size(min = 2, max = 50, message = "用户名长度必须在2-50个字符之间")
    private String username;

    @Size(max = 100, message = "真实姓名不能超过100个字符")
    private String realName;

    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @Size(max = 500, message = "个人简介不能超过500个字符")
    private String bio;

    @Size(max = 500, message = "头像URL不能超过500个字符")
    private String avatarUrl;
}
