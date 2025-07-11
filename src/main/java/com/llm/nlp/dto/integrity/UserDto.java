package com.llm.nlp.dto.integrity;

import lombok.Data;

@Data
public class UserDto {
    private Long id;
    private String username;
    private String password;
    private Integer status; // 激活(0)、未激活(1)
    private Integer isAdmin; // 是否为管理员(0-管理员、1-普通用户)
    private String email;
    private String phone;
} 