package com.llm.nlp.service.integrity;

import com.llm.nlp.dto.integrity.GroupDto;
import com.llm.nlp.dto.integrity.GroupWithUsersDto;
import com.llm.nlp.dto.integrity.KnowledgeBaseDto;
import com.llm.nlp.entity.integrity.Group;
import java.util.List;

public interface GroupService {
    
    /**
     * 创建分组
     */
    Long createGroup(GroupDto groupDto);
    
    /**
     * 更新分组
     */
    boolean updateGroup(Long id, GroupDto groupDto);
    
    /**
     * 删除分组
     */
    boolean deleteGroup(Long id);
    
    /**
     * 根据ID获取分组
     */
    Group getGroupById(Long id);
    
    /**
     * 根据分组名获取分组
     */
    Group getGroupByName(String groupName);
    
    /**
     * 获取所有分组
     */
    List<Group> getAllGroups();
    
    /**
     * 分页查询分组
     */
    List<Group> getGroupsByPage(int page, int size);
    
    /**
     * 获取分组总数
     */
    int getTotalCount();
    
    /**
     * 获取分组及其用户信息
     */
    GroupWithUsersDto getGroupWithUsers(Long groupId);
    
    /**
     * 为分组绑定用户
     */
    boolean bindUsersToGroup(Long groupId, List<Long> userIds);
    
    /**
     * 从分组中移除用户
     */
    boolean removeUsersFromGroup(Long groupId, List<Long> userIds);
    
    /**
     * 获取用户所属的分组（一个用户只能属于一个分组）
     */
    Group getGroupByUserId(Long userId);
    
    /**
     * 为用户绑定分组（内部使用，会先移除用户之前的分组绑定）
     */
    boolean bindUserToGroup(Long userId, Long groupId);
    
    /**
     * 移除用户的分组绑定（内部使用）
     */
    boolean removeUserFromGroup(Long userId);
    
    /**
     * 获取所有分组及其用户和智能体信息
     */
    List<GroupWithUsersDto> getAllGroupsWithUsers();

    /**
     * 为分组绑定智能体
     * @param groupId 分组ID
     * @param agentIds 智能体ID列表（当 status = 0 时可为空）
     * @param status 绑定状态：0 不限（全部智能体），1 指定
     */
    boolean bindAgentsToGroup(Long groupId, List<Long> agentIds, Integer status);

    /**
     * 为分组绑定知识库
     * @param groupId 分组ID
     * @param knowledgeIds 知识库ID列表（当 bindType = 0 时可为空）
     * @param bindType 绑定类型：0 不限（全部知识库），1 指定
     */
    boolean bindKnowledgesToGroup(Long groupId, List<Long> knowledgeIds, Integer bindType);

    /**
     * 获取分组绑定的知识库列表
     * @param groupId 分组ID
     * @return 知识库列表（包含完整信息）
     */
    List<KnowledgeBaseDto> getGroupKnowledges(Long groupId);
} 