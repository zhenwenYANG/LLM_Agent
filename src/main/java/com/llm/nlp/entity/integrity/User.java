package com.llm.nlp.entity.integrity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class User {
    private Long id;
    private String username;
    private String password;
    private Integer status; // 激活(0)、未激活(1)
    private Integer isAdmin; // 是否为管理员(0-管理员、1-普通用户)
    private String email;
    private String phone;
    private String displayName;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
} 