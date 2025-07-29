package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.UserToken;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

@Mapper
public interface UserTokenMapper {

    int insert(UserToken userToken);

    UserToken selectByToken(String token);

    int deleteByToken(String token);

    int deleteByUserId(Long userId);

    int deleteExpired();

    /**
     * 更新过期时间（可选扩展）
     */
    int updateExpireTime(@Param("token") String token, @Param("expireTime") LocalDateTime expireTime);

    UserToken selectValidByUserId(Long userId);
} 