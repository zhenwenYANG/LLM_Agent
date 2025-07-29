package com.llm.nlp.service.integrity;

import java.time.LocalDateTime;

public interface UserTokenService {

    /**
     * 保存 token
     */
    void saveToken(Long userId, String token, LocalDateTime expireTime);

    /**
     * 校验 token 是否有效且未过期
     */
    boolean isTokenValid(String token);

    /**
     * 删除指定 token
     */
    void deleteToken(String token);

    /**
     * 根据用户 ID 删除所有 token（如修改密码后强制下线）
     */
    void deleteTokensByUserId(Long userId);

    /**
     * 获取用户仍然有效的 token，如无则返回 null
     */
    com.llm.nlp.entity.integrity.UserToken getValidToken(Long userId);
} 