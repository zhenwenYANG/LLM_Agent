package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.dto.integrity.LoginDto;
import com.llm.nlp.dto.integrity.UserDto;
import com.llm.nlp.dto.integrity.UserWithGroupDto;
import com.llm.nlp.entity.integrity.User;
import com.llm.nlp.entity.integrity.Group;
import com.llm.nlp.mapper.integrity.UserMapper;
import com.llm.nlp.service.integrity.UserService;
import com.llm.nlp.service.integrity.GroupService;
import com.llm.nlp.util.AESUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserServiceImpl implements UserService {
    
    @Autowired
    private UserMapper userMapper;
    
    @Autowired
    private GroupService groupService;
    
    @Override
    public UserWithGroupDto login(LoginDto loginDto) {
        if (loginDto == null || loginDto.getUsername() == null || loginDto.getPassword() == null) {
            throw new RuntimeException("用户名和密码不能为空");
        }
        
        // 先通过用户名查找用户
        User user = userMapper.selectByUsername(loginDto.getUsername());
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        
        // 验证密码
        String encryptedPassword = AESUtil.encrypt(loginDto.getPassword());
        if (!encryptedPassword.equals(user.getPassword())) {
            throw new RuntimeException("用户名或密码错误");
        }
        
        if (user.getStatus() == null || user.getStatus() == 1) {
            throw new RuntimeException("账号未激活");
        }
        
        // 只允许管理员登录
        if (user.getIsAdmin() == null || user.getIsAdmin() == 1) {
            throw new RuntimeException("只有管理员账号可以登录");
        }
        
        // 获取用户所属分组信息
        return getUserWithGroupById(user.getId());
    }
    
    @Override
    @Transactional
    public Long createUser(UserDto userDto) {
        if (userDto == null || userDto.getUsername() == null || userDto.getPassword() == null) {
            throw new RuntimeException("用户名和密码不能为空");
        }
        
        // 检查用户名是否已存在
        User existingUser = userMapper.selectByUsername(userDto.getUsername());
        if (existingUser != null) {
            throw new RuntimeException("用户名已存在");
        }
        
        User user = new User();
        user.setUsername(userDto.getUsername());
        user.setPassword(AESUtil.encrypt(userDto.getPassword())); // 加密密码
        user.setStatus(userDto.getStatus() != null ? userDto.getStatus() : 0);
        user.setIsAdmin(userDto.getIsAdmin() != null ? userDto.getIsAdmin() : 1); // 默认为普通用户
        user.setEmail(userDto.getEmail());
        user.setPhone(userDto.getPhone());
        user.setDisplayName(userDto.getDisplayName());

        int result = userMapper.insert(user);
        if (result <= 0) {
            throw new RuntimeException("创建用户失败");
        }
        
        Long userId = user.getId();
        
        // 处理分组绑定
        if (userDto.getGroupId() != null) {
            groupService.bindUserToGroup(userId, userDto.getGroupId());
        }
        
        return userId;
    }
    
    @Override
    @Transactional
    public boolean updateUser(Long id, UserDto userDto) {
        if (id == null || userDto == null) {
            throw new RuntimeException("用户ID和用户信息不能为空");
        }
        
        User existingUser = userMapper.selectById(id);
        if (existingUser == null) {
            throw new RuntimeException("用户不存在");
        }
        
        // 如果用户名有变更，检查新用户名是否已存在
        if (userDto.getUsername() != null && !userDto.getUsername().equals(existingUser.getUsername())) {
            User userWithSameName = userMapper.selectByUsername(userDto.getUsername());
            if (userWithSameName != null && !userWithSameName.getId().equals(id)) {
                throw new RuntimeException("用户名已存在");
            }
        }
        
        User user = new User();
        user.setId(id);
        user.setUsername(userDto.getUsername());
        if (userDto.getPassword() != null && !userDto.getPassword().trim().isEmpty()) {
            user.setPassword(AESUtil.encrypt(userDto.getPassword())); // 加密密码
        }
        user.setStatus(userDto.getStatus());
        user.setIsAdmin(userDto.getIsAdmin());
        user.setEmail(userDto.getEmail());
        user.setPhone(userDto.getPhone());
        user.setDisplayName(userDto.getDisplayName());
        
        boolean updateResult = userMapper.update(user) > 0;
        
        // 处理分组绑定变更
        if (userDto.getGroupId() != null) {
            groupService.bindUserToGroup(id, userDto.getGroupId());
        } else {
            groupService.removeUserFromGroup(id);
        }
        
        return updateResult;
    }
    
    @Override
    @Transactional
    public boolean deleteUser(Long id) {
        if (id == null) {
            throw new RuntimeException("用户ID不能为空");
        }
        
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        
        // 不允许删除管理员用户
        if (user.getIsAdmin() != null && user.getIsAdmin() == 0) {
            throw new RuntimeException("不能删除管理员用户");
        }
        
        // 先移除用户的分组绑定
        groupService.removeUserFromGroup(id);
        
        return userMapper.deleteById(id) > 0;
    }
    
    @Override
    public User getUserById(Long id) {
        if (id == null) {
            throw new RuntimeException("用户ID不能为空");
        }
        return userMapper.selectById(id);
    }
    
    @Override
    public UserWithGroupDto getUserWithGroupById(Long id) {
        User user = getUserById(id);
        if (user == null) {
            return null;
        }
        
        UserWithGroupDto dto = new UserWithGroupDto();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setStatus(user.getStatus());
        dto.setIsAdmin(user.getIsAdmin());
        dto.setEmail(user.getEmail());
        dto.setPhone(user.getPhone());
        dto.setCreateTime(user.getCreateTime());
        dto.setUpdateTime(user.getUpdateTime());
        
        // 获取分组信息
        Group group = groupService.getGroupByUserId(user.getId());
        if (group != null) {
            dto.setGroupId(group.getId());
            UserWithGroupDto.GroupInfo groupInfo = new UserWithGroupDto.GroupInfo();
            groupInfo.setId(group.getId());
            groupInfo.setGroupName(group.getGroupName());
            groupInfo.setGroupDescription(group.getGroupDescription());
            dto.setGroup(groupInfo);
        }
        
        return dto;
    }
    
    @Override
    public User getUserByUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            throw new RuntimeException("用户名不能为空");
        }
        return userMapper.selectByUsername(username);
    }
    
    @Override
    public List<User> getAllUsers() {
        return userMapper.selectAll();
    }
    
    @Override
    public List<User> getUsersByPage(int page, int size) {
        int offset = (page - 1) * size;
        return userMapper.selectByPage(offset, size);
    }
    
    @Override
    public int getTotalCount() {
        return userMapper.count();
    }
    
    @Override
    public List<User> getUsersByGroupId(Long groupId) {
        if (groupId == null) {
            throw new RuntimeException("分组ID不能为空");
        }
        return userMapper.selectByGroupId(groupId);
    }
    

} 