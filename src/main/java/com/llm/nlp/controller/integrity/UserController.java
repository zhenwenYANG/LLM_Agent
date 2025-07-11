package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.integrity.LoginDto;
import com.llm.nlp.dto.integrity.UserDto;
import com.llm.nlp.entity.integrity.User;
import com.llm.nlp.service.integrity.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/integrity/user")
public class UserController {
    
    @Autowired
    private UserService userService;
    
    /**
     * 用户登录
     */
    @PostMapping("/login")
    public ApiResult<User> login(@RequestBody LoginDto loginDto) {
        try {
            User user = userService.login(loginDto);
            // 返回时清除密码信息
            user.setPassword(null);
            return ApiResult.success(user, "登录成功");
        } catch (Exception e) {
            return ApiResult.error(401, e.getMessage());
        }
    }
    
    /**
     * 创建用户
     */
    @PostMapping
    public ApiResult<Long> createUser(@RequestBody UserDto userDto) {
        try {
            Long id = userService.createUser(userDto);
            if (id != null) {
                return ApiResult.success(id, "用户创建成功");
            } else {
                return ApiResult.error("用户创建失败");
            }
        } catch (Exception e) {
            return ApiResult.error("创建异常: " + e.getMessage());
        }
    }
    
    /**
     * 更新用户
     */
    @PutMapping("/{id}")
    public ApiResult<Boolean> updateUser(@PathVariable Long id, @RequestBody UserDto userDto) {
        try {
            boolean result = userService.updateUser(id, userDto);
            return result ? ApiResult.success(true, "用户更新成功") : ApiResult.error("用户更新失败");
        } catch (Exception e) {
            return ApiResult.error("更新异常: " + e.getMessage());
        }
    }
    
    /**
     * 删除用户
     */
    @DeleteMapping("/{id}")
    public ApiResult<Boolean> deleteUser(@PathVariable Long id) {
        try {
            boolean result = userService.deleteUser(id);
            return result ? ApiResult.success(true, "用户删除成功") : ApiResult.error("用户删除失败");
        } catch (Exception e) {
            return ApiResult.error("删除异常: " + e.getMessage());
        }
    }
    
    /**
     * 根据ID获取用户
     */
    @GetMapping("/{id}")
    public ApiResult<User> getUserById(@PathVariable Long id) {
        try {
            User user = userService.getUserById(id);
            if (user != null) {
                // 清除密码信息
                user.setPassword(null);
                return ApiResult.success(user);
            } else {
                return ApiResult.error("用户不存在");
            }
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
    
    /**
     * 根据用户名获取用户
     */
    @GetMapping("/username/{username}")
    public ApiResult<User> getUserByUsername(@PathVariable String username) {
        try {
            User user = userService.getUserByUsername(username);
            if (user != null) {
                // 清除密码信息
                user.setPassword(null);
                return ApiResult.success(user);
            } else {
                return ApiResult.error("用户不存在");
            }
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
    
    /**
     * 获取所有用户
     */
    @GetMapping
    public ApiResult<List<User>> getAllUsers() {
        try {
            List<User> users = userService.getAllUsers();
            // 清除密码信息
            users.forEach(user -> user.setPassword(null));
            return ApiResult.success(users);
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
    
    /**
     * 分页查询用户
     */
    @GetMapping("/page")
    public ApiResult<Map<String, Object>> getUsersByPage(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            List<User> users = userService.getUsersByPage(page, size);
            int total = userService.getTotalCount();
            
            // 清除密码信息
            users.forEach(user -> user.setPassword(null));
            
            Map<String, Object> result = new HashMap<>();
            result.put("list", users);
            result.put("total", total);
            result.put("page", page);
            result.put("size", size);
            
            return ApiResult.success(result);
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
} 