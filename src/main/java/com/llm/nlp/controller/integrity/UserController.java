package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.integrity.GroupDto;
import com.llm.nlp.dto.integrity.LoginDto;
import com.llm.nlp.dto.integrity.UserDto;
import com.llm.nlp.dto.integrity.UserWithGroupDto;
import com.llm.nlp.entity.integrity.Group;
import com.llm.nlp.entity.integrity.User;
import com.llm.nlp.service.integrity.GroupService;
import com.llm.nlp.service.integrity.UserService;
import com.llm.nlp.service.integrity.UserTokenService;
import com.llm.nlp.util.JwtUtil;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import org.casbin.casdoor.entity.CasdoorUser;
import org.casbin.casdoor.service.CasdoorAuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/integrity/user")
public class UserController {

    private static final Logger logger = LoggerFactory.getLogger(UserController.class);

    @Autowired
    private UserService userService;

    @Autowired
    private GroupService groupService;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserTokenService userTokenService;

    @Resource
    private CasdoorAuthService casdoorAuthService;

    @Value("${casdoor.redirect-url}")
    private String casdoorRedirectUrl;

    @Value("${casdoor.redirect-url-h5}")
    private String casdoorRedirectUrlH5;

    @Value("${casdoor.redirect-url-h5-dev}")
    private String casdoorRedirectUrlH5Dev;

    /**
     * 用户登录
     */
    @PostMapping("/login")
    public ApiResult<Map<String, Object>> login(@RequestBody LoginDto loginDto) {
        try {
            UserWithGroupDto user = userService.login(loginDto);
            // 查询是否已有有效 token
            com.llm.nlp.entity.integrity.UserToken existing = userTokenService.getValidToken(user.getId());
            String token = null;

            boolean needNewToken = true;
            if (existing != null) {
                // 再次校验 JWT 本身是否过期，防止数据库时间与 JWT 的 exp 不一致
                if (jwtUtil.validateToken(existing.getToken())) {
                    token = existing.getToken();
                    needNewToken = false; // 继续复用
                } else {
                    // JWT 已经过期，删除旧记录
                    userTokenService.deleteToken(existing.getToken());
                }
            }

            if (needNewToken) {
                // 生成新的 token，并扩展一个月（由 jwt.expire 配置决定）
                token = jwtUtil.generateToken(user.getUsername(), user.getId());
                java.time.LocalDateTime expireTime = java.time.LocalDateTime.now()
                        .plus(java.time.Duration.ofMillis(jwtUtil.getExpirationTime()));
                // 移除历史 token 后保存
                userTokenService.deleteTokensByUserId(user.getId());
                userTokenService.saveToken(user.getId(), token, expireTime);
            }

            // 返回用户信息和 token
            Map<String, Object> result = new HashMap<>();
            result.put("user", user);
            result.put("token", token);

            return ApiResult.success(result, "登录成功");
        } catch (Exception e) {
            return ApiResult.error(401, e.getMessage());
        }
    }

    /**
     * 创建用户（包含分组绑定）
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
     * 更新用户（包含分组绑定）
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
     * 根据ID获取用户及分组信息
     */
    @GetMapping("/{id}/detail")
    public ApiResult<UserWithGroupDto> getUserWithGroupById(@PathVariable Long id) {
        try {
            UserWithGroupDto user = userService.getUserWithGroupById(id);
            return user != null ? ApiResult.success(user) : ApiResult.error("用户不存在");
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

    /**
     * 根据分组ID获取用户列表
     */
    @GetMapping("/group/{groupId}")
    public ApiResult<List<User>> getUsersByGroupId(@PathVariable Long groupId) {
        try {
            List<User> users = userService.getUsersByGroupId(groupId);
            // 清除密码信息
            users.forEach(user -> user.setPassword(null));
            return ApiResult.success(users);
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }

    /**
     * Casdoor 登录入口
     */
    @GetMapping("/casdoor/login")
    public void casdoorLogin(@RequestParam(required = false) String platform, @RequestParam(required = false) String env,HttpServletResponse response) throws IOException {
        try {
            String redirectUrl;
            if ("h5".equals(platform)) {
                if("dev".equals(env)){
                    redirectUrl = casdoorAuthService.getSigninUrl(casdoorRedirectUrlH5Dev);
                }else {
                    redirectUrl = casdoorAuthService.getSigninUrl(casdoorRedirectUrlH5);
                }
            } else {
                redirectUrl = casdoorAuthService.getSigninUrl(casdoorRedirectUrl);
            }
            response.sendRedirect(redirectUrl);
        } catch (Exception e) {
            logger.error("Casdoor 登录重定向失败", e);
            throw e;
        }
    }

    /**
     * Casdoor 登录回调
     */
    @GetMapping("/casdoor/token")
    public ApiResult<Map<String, Object>> handleCasdoorToken(@RequestParam String code, @RequestParam String state) {
        try {
            // 获取Casdoor token
            String casdoorToken = casdoorAuthService.getOAuthToken(code, state);
            // 解析用户信息
            CasdoorUser casdoorUser = casdoorAuthService.parseJwtToken(casdoorToken);

            // 检查用户是否存在于本地系统
            User localUser = userService.getUserByUsername(casdoorUser.getName());
            if (localUser == null) {
                // 如果用户不存在，创建新用户
                UserDto newUser = new UserDto();
                newUser.setUsername(casdoorUser.getName());
                newUser.setEmail(casdoorUser.getEmail());
                newUser.setStatus(0);
                // 使用Casdoor用户ID作为密码
                newUser.setPassword("Aa1234567890");
                newUser.setDisplayName(casdoorUser.getDisplayName());

                // 查找默认分组并绑定
                Group defaultGroup = groupService.getGroupByName("默认分组");
                if (defaultGroup == null) {
                    // 如果默认分组不存在，创建一个
                    GroupDto defaultGroupDto = new GroupDto();
                    defaultGroupDto.setGroupName("默认分组");
                    defaultGroupDto.setGroupDescription("系统自动创建的默认分组");
                    defaultGroupDto.setStatus(1); // 不限制智能体访问
                    Long defaultGroupId = groupService.createGroup(defaultGroupDto);
                    newUser.setGroupId(defaultGroupId);
                } else {
                    newUser.setGroupId(defaultGroup.getId());
                }

                Long userId = userService.createUser(newUser);
                localUser = userService.getUserById(userId);
            } else if (casdoorUser.getDisplayName() != null && !casdoorUser.getDisplayName().equals(localUser.getDisplayName())) {
                // 如果displayName发生变化，更新本地用户信息
                UserDto updateUser = new UserDto();
                updateUser.setDisplayName(casdoorUser.getDisplayName());
                userService.updateUser(localUser.getId(), updateUser);
                localUser = userService.getUserById(localUser.getId());
            }

            // 生成本地系统的JWT token
            // 查询是否已有有效 token
            com.llm.nlp.entity.integrity.UserToken existing = userTokenService.getValidToken(localUser.getId());
            String token = null;
            boolean needNewToken = true;
            if (existing != null) {
                if (jwtUtil.validateToken(existing.getToken())) {
                    token = existing.getToken();
                    needNewToken = false;
                } else {
                    userTokenService.deleteToken(existing.getToken());
                }
            }

            if (needNewToken) {
                token = jwtUtil.generateToken(localUser.getUsername(), localUser.getId());
                java.time.LocalDateTime expireTime = java.time.LocalDateTime.now()
                        .plus(java.time.Duration.ofMillis(jwtUtil.getExpirationTime()));
                userTokenService.deleteTokensByUserId(localUser.getId());
                userTokenService.saveToken(localUser.getId(), token, expireTime);
            }

            // 返回用户信息和token
            Map<String, Object> result = new HashMap<>();
            result.put("user", casdoorUser);
            result.put("token", token);
            result.put("userId", localUser.getId());

            return ApiResult.success(result, "登录成功");
        } catch (Exception e) {
            logger.error("Casdoor token处理失败", e);
            return ApiResult.error("登录失败: " + e.getMessage());
        }
    }

    /**
     * 退出登录
     */
    @PostMapping("/logout")
    public ApiResult<Boolean> logout(jakarta.servlet.http.HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
            userTokenService.deleteToken(token);
        }
        return ApiResult.success(true, "退出成功");
    }
} 