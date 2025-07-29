package com.llm.nlp.entity.integrity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户 Token 实体，用于持久化登录令牌
 */
@Data
public class UserToken {
    private Long id;
    private Long userId;
    private String token;
    /**
     * 过期时间
     */
    private LocalDateTime expireTime;
    private LocalDateTime createTime;
} 