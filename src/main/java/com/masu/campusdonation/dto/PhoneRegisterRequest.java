package com.masu.campusdonation.dto;

import lombok.Data;

import javax.validation.constraints.AssertTrue;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

@Data
public class PhoneRegisterRequest {

    @NotBlank(message = "用户名不能为空")
    @Size(min = 1, max = 20, message = "用户名长度必须在1-20个字符之间")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 8, max = 20, message = "密码长度必须在8-20个字符之间")
    private String password;

    @NotBlank(message = "确认密码不能为空")
    private String confirmPassword;

    @NotBlank(message = "学号/工号不能为空")
    @Size(min = 8, max = 20, message = "学号/工号长度必须在8-20个字符之间")
    private String studentId;

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^\\d{6,20}$", message = "手机号格式不正确")
    private String phone;

    @NotBlank(message = "短信验证码不能为空")
    @Size(min = 6, max = 6, message = "验证码必须为6位数字")
    private String smsCode;

    @NotBlank(message = "请上传学生证照片")
    private String studentIdImageUrl;

    @AssertTrue(message = "必须同意用户协议")
    private Boolean agreeTerms;
}

