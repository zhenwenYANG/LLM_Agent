package com.llm.nlp.service.integrity;

import com.llm.nlp.dto.integrity.LoginDto;
import com.llm.nlp.dto.integrity.UserDto;
import com.llm.nlp.entity.integrity.User;
import java.util.List;

public interface UserService {
    
    /**
     * 用户登录
     */
    User login(LoginDto loginDto);
    
    /**
     * 创建用户
     */
    Long createUser(UserDto userDto);
    
    /**
     * 更新用户
     */
    boolean updateUser(Long id, UserDto userDto);
    
    /**
     * 删除用户
     */
    boolean deleteUser(Long id);
    
    /**
     * 根据ID获取用户
     */
    User getUserById(Long id);
    
    /**
     * 根据用户名获取用户
     */
    User getUserByUsername(String username);
    
    /**
     * 获取所有用户
     */
    List<User> getAllUsers();
    
    /**
     * 分页查询用户
     */
    List<User> getUsersByPage(int page, int size);
    
    /**
     * 获取用户总数
     */
    int getTotalCount();
} 