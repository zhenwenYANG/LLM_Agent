package com.llm.nlp.service.integrity;

import com.llm.nlp.dto.integrity.LoginDto;
import com.llm.nlp.dto.integrity.UserDto;
import com.llm.nlp.dto.integrity.UserWithGroupDto;
import com.llm.nlp.entity.integrity.User;
import java.util.List;

public interface UserService {
    
    /**
     * 用户登录
     */
    UserWithGroupDto login(LoginDto loginDto);
    
    /**
     * 创建用户（包含分组绑定逻辑）
     */
    Long createUser(UserDto userDto);
    
    /**
     * 更新用户（包含分组绑定逻辑）
     */
    boolean updateUser(Long id, UserDto userDto);
    
    /**
     * 删除用户（会同时移除分组绑定）
     */
    boolean deleteUser(Long id);
    
    /**
     * 根据ID获取用户
     */
    User getUserById(Long id);
    
    /**
     * 根据ID获取用户及分组信息
     */
    UserWithGroupDto getUserWithGroupById(Long id);
    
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
    
    /**
     * 根据分组ID获取用户列表
     */
    List<User> getUsersByGroupId(Long groupId);
} 