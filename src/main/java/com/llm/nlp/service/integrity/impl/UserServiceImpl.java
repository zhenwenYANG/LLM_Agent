package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.dto.integrity.LoginDto;
import com.llm.nlp.dto.integrity.UserDto;
import com.llm.nlp.entity.integrity.User;
import com.llm.nlp.mapper.integrity.UserMapper;
import com.llm.nlp.service.integrity.UserService;
import com.llm.nlp.util.AESUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserMapper userMapper;

    @Override
    public User login(LoginDto loginDto) {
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

        if (null == user.getStatus() || user.getStatus() == 1) {
            throw new RuntimeException("账号未激活");
        }

        // 只允许管理员登录
        if (user.getIsAdmin() == null || user.getIsAdmin() == 1) {
            throw new RuntimeException("只有管理员账号可以登录");
        }

        return user;
    }

    @Override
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

        int result = userMapper.insert(user);
        return result > 0 ? user.getId() : null;
    }

    @Override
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

        return userMapper.updateById(user) > 0;
    }

    @Override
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
} 