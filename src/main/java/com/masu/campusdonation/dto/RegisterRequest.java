package com.masu.campusdonation.dto;

import lombok.Data;

import javax.validation.constraints.AssertTrue;
import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

@Data
public class RegisterRequest {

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

    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;

    @NotBlank(message = "验证码不能为空")
    @Size(min = 6, max = 6, message = "验证码必须为6位数字")
    private String code;

    /**
     * 邮箱类型：campus 或 normal
     */
    @NotBlank(message = "邮箱类型不能为空")
    private String emailType = "normal";

    /**
     * 普通邮箱注册需要上传的学生证/工作证图片 URL（校园邮箱可为空）
     */
    private String studentIdImageUrl;

    @NotNull(message = "必须同意用户协议")
    @AssertTrue(message = "必须同意用户协议")
    private Boolean agreeTerms;
}
