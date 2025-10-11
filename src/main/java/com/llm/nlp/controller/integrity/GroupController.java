package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.integrity.GroupBindKnowledgeDto;
import com.llm.nlp.dto.integrity.GroupDto;
import com.llm.nlp.dto.integrity.GroupWithUsersDto;
import com.llm.nlp.dto.integrity.KnowledgeBaseDto;
import com.llm.nlp.entity.integrity.Group;
import com.llm.nlp.service.integrity.GroupService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/integrity/group")
public class GroupController {
    
    @Autowired
    private GroupService groupService;
    
    /**
     * 创建分组
     */
    @PostMapping
    public ApiResult<Long> createGroup(@RequestBody GroupDto groupDto) {
        try {
            Long id = groupService.createGroup(groupDto);
            if (id != null) {
                return ApiResult.success(id, "分组创建成功");
            } else {
                return ApiResult.error("分组创建失败");
            }
        } catch (Exception e) {
            return ApiResult.error("创建异常: " + e.getMessage());
        }
    }
    
    /**
     * 更新分组
     */
    @PutMapping("/{id}")
    public ApiResult<Boolean> updateGroup(@PathVariable Long id, @RequestBody GroupDto groupDto) {
        try {
            boolean result = groupService.updateGroup(id, groupDto);
            return result ? ApiResult.success(true, "分组更新成功") : ApiResult.error("分组更新失败");
        } catch (Exception e) {
            return ApiResult.error("更新异常: " + e.getMessage());
        }
    }
    
    /**
     * 删除分组
     */
    @DeleteMapping("/{id}")
    public ApiResult<Boolean> deleteGroup(@PathVariable Long id) {
        try {
            boolean result = groupService.deleteGroup(id);
            return result ? ApiResult.success(true, "分组删除成功") : ApiResult.error("分组删除失败");
        } catch (Exception e) {
            return ApiResult.error("删除异常: " + e.getMessage());
        }
    }
    
    /**
     * 根据ID获取分组
     */
    @GetMapping("/{id}")
    public ApiResult<Group> getGroupById(@PathVariable Long id) {
        try {
            Group group = groupService.getGroupById(id);
            return group != null ? ApiResult.success(group) : ApiResult.error("分组不存在");
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
    
    /**
     * 根据分组名获取分组
     */
    @GetMapping("/name/{groupName}")
    public ApiResult<Group> getGroupByName(@PathVariable String groupName) {
        try {
            Group group = groupService.getGroupByName(groupName);
            return group != null ? ApiResult.success(group) : ApiResult.error("分组不存在");
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
    
    /**
     * 获取所有分组
     */
    @GetMapping
    public ApiResult<List<GroupWithUsersDto>> getAllGroups() {
        try {
            List<GroupWithUsersDto> groups = groupService.getAllGroupsWithUsers();
            return ApiResult.success(groups);
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
    
    /**
     * 分页查询分组
     */
    @GetMapping("/page")
    public ApiResult<Map<String, Object>> getGroupsByPage(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            List<Group> groups = groupService.getGroupsByPage(page, size);
            int total = groupService.getTotalCount();
            
            Map<String, Object> result = new HashMap<>();
            result.put("list", groups);
            result.put("total", total);
            result.put("page", page);
            result.put("size", size);
            
            return ApiResult.success(result);
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
    
    /**
     * 获取分组及其用户信息
     */
    @GetMapping("/{id}/users")
    public ApiResult<GroupWithUsersDto> getGroupWithUsers(@PathVariable Long id) {
        try {
            GroupWithUsersDto groupWithUsers = groupService.getGroupWithUsers(id);
            return groupWithUsers != null ? ApiResult.success(groupWithUsers) : ApiResult.error("分组不存在");
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
    
    /**
     * 为分组绑定用户
     */
    @PostMapping("/{id}/users")
    public ApiResult<Boolean> bindUsersToGroup(@PathVariable Long id, @RequestBody List<Long> userIds) {
        try {
            boolean result = groupService.bindUsersToGroup(id, userIds);
            return result ? ApiResult.success(true, "用户绑定成功") : ApiResult.error("用户绑定失败");
        } catch (Exception e) {
            return ApiResult.error("绑定异常: " + e.getMessage());
        }
    }
    
    /**
     * 从分组中移除用户
     */
    @DeleteMapping("/{id}/users")
    public ApiResult<Boolean> removeUsersFromGroup(@PathVariable Long id, @RequestBody List<Long> userIds) {
        try {
            boolean result = groupService.removeUsersFromGroup(id, userIds);
            return result ? ApiResult.success(true, "用户移除成功") : ApiResult.error("用户移除失败");
        } catch (Exception e) {
            return ApiResult.error("移除异常: " + e.getMessage());
        }
    }
    
    /**
     * 获取用户所属的分组（一个用户只能属于一个分组）
     */
    @GetMapping("/user/{userId}")
    public ApiResult<Group> getGroupByUserId(@PathVariable Long userId) {
        try {
            Group group = groupService.getGroupByUserId(userId);
            return group != null ? ApiResult.success(group) : ApiResult.success(null, "用户未绑定分组");
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }

    /**
     * 为分组绑定知识库
     */
    @PostMapping("/{id}/knowledge")
    public ApiResult<Boolean> bindKnowledgesToGroup(@PathVariable Long id, @RequestBody GroupBindKnowledgeDto bindDto) {
        try {
            if (bindDto == null) {
                return ApiResult.error("请求参数不能为空");
            }

            if (bindDto.getBindType() == null) {
                return ApiResult.error("绑定类型不能为空");
            }

            boolean result = groupService.bindKnowledgesToGroup(id, bindDto.getKnowledgeIds(), bindDto.getBindType());
            return result ? ApiResult.success(true, "知识库绑定成功") : ApiResult.error("知识库绑定失败");
        } catch (Exception e) {
            return ApiResult.error("绑定异常: " + e.getMessage());
        }
    }

    /**
     * 获取分组绑定的知识库列表
     */
    @GetMapping("/{id}/knowledge")
    public ApiResult<List<KnowledgeBaseDto>> getGroupKnowledges(@PathVariable Long id) {
        try {
            List<KnowledgeBaseDto> knowledges = groupService.getGroupKnowledges(id);
            return ApiResult.success(knowledges);
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
} 