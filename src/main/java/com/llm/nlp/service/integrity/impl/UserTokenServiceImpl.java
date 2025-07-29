package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.entity.integrity.UserToken;
import com.llm.nlp.mapper.integrity.UserTokenMapper;
import com.llm.nlp.service.integrity.UserTokenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class UserTokenServiceImpl implements UserTokenService {

    @Autowired
    private UserTokenMapper userTokenMapper;

    @Override
    @Transactional
    public void saveToken(Long userId, String token, LocalDateTime expireTime) {
        UserToken ut = new UserToken();
        ut.setUserId(userId);
        ut.setToken(token);
        ut.setExpireTime(expireTime);
        userTokenMapper.insert(ut);
    }

    @Override
    public boolean isTokenValid(String token) {
        if (token == null || token.trim().isEmpty()) {
            return false;
        }
        UserToken ut = userTokenMapper.selectByToken(token);
        return ut != null && ut.getExpireTime() != null && ut.getExpireTime().isAfter(LocalDateTime.now());
    }

    @Override
    public void deleteToken(String token) {
        if (token == null) {
            return;
        }
        userTokenMapper.deleteByToken(token);
    }

    @Override
    public void deleteTokensByUserId(Long userId) {
        if (userId == null) {
            return;
        }
        userTokenMapper.deleteByUserId(userId);
    }

    @Override
    public UserToken getValidToken(Long userId) {
        if (userId == null) {
            return null;
        }
        return userTokenMapper.selectValidByUserId(userId);
    }
} 