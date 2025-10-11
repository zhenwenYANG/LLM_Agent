package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.dto.integrity.GroupDto;
import com.llm.nlp.dto.integrity.GroupWithUsersDto;
import com.llm.nlp.dto.integrity.KnowledgeBaseDto;
import com.llm.nlp.dto.integrity.UserWithGroupDto;
import com.llm.nlp.entity.integrity.CsKnowledgeGroup;
import com.llm.nlp.entity.integrity.Group;
import com.llm.nlp.entity.integrity.UserGroup;
import com.llm.nlp.mapper.integrity.AgentGroupMapper;
import com.llm.nlp.mapper.integrity.CsAgentMapper;
import com.llm.nlp.mapper.integrity.CsKnowledgeBaseMapper;
import com.llm.nlp.mapper.integrity.CsKnowledgeGroupMapper;
import com.llm.nlp.mapper.integrity.GroupMapper;
import com.llm.nlp.mapper.integrity.UserGroupMapper;
import com.llm.nlp.service.integrity.GroupService;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class GroupServiceImpl implements GroupService {

    @Autowired
    private GroupMapper groupMapper;

    @Autowired
    private UserGroupMapper userGroupMapper;

    @Resource
    private AgentGroupMapper agentGroupMapper;

    @Resource
    private CsAgentMapper csAgentMapper;

    @Resource
    private CsKnowledgeGroupMapper csKnowledgeGroupMapper;

    @Resource
    private CsKnowledgeBaseMapper csKnowledgeBaseMapper;

    @Override
    @Transactional
    public Long createGroup(GroupDto groupDto) {
        if (groupDto == null || groupDto.getGroupName() == null || groupDto.getGroupName().trim().isEmpty()) {
            throw new RuntimeException("分组名称不能为空");
        }

        // 检查分组名是否已存在
        Group existingGroup = groupMapper.selectByGroupName(groupDto.getGroupName());
        if (existingGroup != null) {
            throw new RuntimeException("分组名称已存在");
        }

        Group group = new Group();
        group.setGroupName(groupDto.getGroupName());
        group.setGroupDescription(groupDto.getGroupDescription());
        // 默认 0 = 不限
        group.setStatus(groupDto.getStatus() != null ? groupDto.getStatus() : 0);

        int result = groupMapper.insert(group);
        if (result <= 0) {
            throw new RuntimeException("创建分组失败");
        }

        Long groupId = group.getId();

        // 绑定用户到分组
        if (groupDto.getUserIds() != null && !groupDto.getUserIds().isEmpty()) {
            bindUsersToGroup(groupId, groupDto.getUserIds());
        }

        // 绑定智能体到分组
        if (groupDto.getStatus() != null || (groupDto.getAgentIds() != null && !groupDto.getAgentIds().isEmpty())) {
            bindAgentsToGroup(groupId, groupDto.getAgentIds(), groupDto.getStatus());
        }

        return groupId;
    }

    @Override
    @Transactional
    public boolean updateGroup(Long id, GroupDto groupDto) {
        if (id == null || groupDto == null) {
            throw new RuntimeException("分组ID和分组信息不能为空");
        }

        Group existingGroup = groupMapper.selectById(id);
        if (existingGroup == null) {
            throw new RuntimeException("分组不存在");
        }

        // 如果分组名有变更，检查新分组名是否已存在
        if (groupDto.getGroupName() != null && !groupDto.getGroupName().equals(existingGroup.getGroupName())) {
            Group groupWithSameName = groupMapper.selectByGroupName(groupDto.getGroupName());
            if (groupWithSameName != null && !groupWithSameName.getId().equals(id)) {
                throw new RuntimeException("分组名称已存在");
            }
        }

        Group group = new Group();
        group.setId(id);
        group.setGroupName(groupDto.getGroupName());
        group.setGroupDescription(groupDto.getGroupDescription());
        group.setStatus(groupDto.getStatus());

        boolean updateResult = groupMapper.update(group) > 0;

        // 更新用户绑定关系
        if (groupDto.getUserIds() != null) {
            // 重新绑定用户（内部会先删除现有绑定关系）
            if (!groupDto.getUserIds().isEmpty()) {
                bindUsersToGroup(id, groupDto.getUserIds());
            } else {
                // 如果用户列表为空，则删除该分组下所有用户绑定
                userGroupMapper.deleteByGroupId(id);
            }
        }

        // 更新智能体绑定关系
        if (groupDto.getStatus() != null || (groupDto.getAgentIds() != null && !groupDto.getAgentIds().isEmpty())) {
            bindAgentsToGroup(id, groupDto.getAgentIds(), groupDto.getStatus());
        }

        return updateResult;
    }

    @Override
    @Transactional
    public boolean deleteGroup(Long id) {
        // 先删除用户-分组绑定关系
        userGroupMapper.deleteByGroupId(id);
        // 再删除智能体-分组绑定关系
        agentGroupMapper.deleteByGroupId(id);
        // 最后删除分组
        int affected = groupMapper.deleteById(id);
        return affected > 0;
    }

    @Override
    public Group getGroupById(Long id) {
        if (id == null) {
            throw new RuntimeException("分组ID不能为空");
        }
        return groupMapper.selectById(id);
    }

    @Override
    public Group getGroupByName(String groupName) {
        if (groupName == null || groupName.trim().isEmpty()) {
            throw new RuntimeException("分组名称不能为空");
        }
        return groupMapper.selectByGroupName(groupName);
    }

    @Override
    public List<Group> getAllGroups() {
        return groupMapper.selectAll();
    }

    @Override
    public List<Group> getGroupsByPage(int page, int size) {
        int offset = (page - 1) * size;
        return groupMapper.selectByPage(offset, size);
    }

    @Override
    public int getTotalCount() {
        return groupMapper.count();
    }

    @Override
    public GroupWithUsersDto getGroupWithUsers(Long id) {
        Group group = groupMapper.selectById(id);
        if (group == null) {
            return null;
        }
        GroupWithUsersDto dto = new GroupWithUsersDto();
        dto.setId(group.getId());
        dto.setGroupName(group.getGroupName());
        dto.setGroupDescription(group.getGroupDescription());
        dto.setStatus(group.getStatus());
        dto.setCreateTime(group.getCreateTime());
        dto.setUpdateTime(group.getUpdateTime());
        // 查询分组下的用户
        List<UserWithGroupDto> users = userGroupMapper.selectUsersByGroupId(id);
        if (users != null && !users.isEmpty()) {
            List<GroupWithUsersDto.UserInfo> userInfos = users.stream()
                    .map(u -> {
                        GroupWithUsersDto.UserInfo info = new GroupWithUsersDto.UserInfo();
                        info.setId(u.getId());
                        info.setUsername(u.getUsername());
                        info.setIsAdmin(u.getIsAdmin());
                        return info;
                    })
                    .collect(Collectors.toList());
            dto.setUsers(userInfos);
        }
        if (group.getStatus() != null) {
            if (group.getStatus() == 0) {
                // 不限：返回系统中全部智能体
                List<GroupWithUsersDto.AgentSimpleDto> agents = csAgentMapper.selectAll(null)
                        .stream()
                        .map(agent -> new GroupWithUsersDto.AgentSimpleDto(agent.getId(), agent.getName()))
                        .collect(Collectors.toList());
                dto.setAgents(agents);
            } else if (group.getStatus() == 1) {
                // 指定：返回已绑定的智能体
                List<Long> agentIds = agentGroupMapper.selectAgentIdsByGroupId(id);
                if (agentIds != null && !agentIds.isEmpty()) {
                    List<GroupWithUsersDto.AgentSimpleDto> agents = csAgentMapper.selectByIds(agentIds)
                            .stream()
                            .map(agent -> new GroupWithUsersDto.AgentSimpleDto(agent.getId(), agent.getName()))
                            .collect(Collectors.toList());
                    dto.setAgents(agents);
                }
            }
        }
        return dto;
    }

    @Override
    @Transactional
    public boolean bindUsersToGroup(Long groupId, List<Long> userIds) {
        if (groupId == null || userIds == null || userIds.isEmpty()) {
            return false;
        }

        // 先删除该分组下所有用户的绑定关系
        userGroupMapper.deleteByGroupId(groupId);

        // 然后为每个用户重新绑定到该分组（先移除用户之前的分组绑定）
        for (Long userId : userIds) {
            // 删除该用户之前的分组绑定关系（确保一个用户只能属于一个分组）
            userGroupMapper.deleteByUserId(userId);

            // 绑定用户到新分组
            UserGroup userGroup = new UserGroup();
            userGroup.setUserId(userId);
            userGroup.setGroupId(groupId);
            userGroupMapper.insert(userGroup);
        }

        return true;
    }

    @Override
    @Transactional
    public boolean removeUsersFromGroup(Long groupId, List<Long> userIds) {
        if (groupId == null || userIds == null || userIds.isEmpty()) {
            return false;
        }

        for (Long userId : userIds) {
            userGroupMapper.deleteByUserIdAndGroupId(userId, groupId);
        }

        return true;
    }

    @Override
    public Group getGroupByUserId(Long userId) {
        if (userId == null) {
            throw new RuntimeException("用户ID不能为空");
        }

        List<Long> groupIds = userGroupMapper.selectGroupIdsByUserId(userId);
        if (groupIds.isEmpty()) {
            return null;
        }

        // 一个用户只能属于一个分组，取第一个
        Long groupId = groupIds.get(0);
        return groupMapper.selectById(groupId);
    }

    @Override
    @Transactional
    public boolean bindUserToGroup(Long userId, Long groupId) {
        if (userId == null || groupId == null) {
            throw new RuntimeException("用户ID和分组ID不能为空");
        }

        // 检查分组是否存在
        Group group = groupMapper.selectById(groupId);
        if (group == null) {
            throw new RuntimeException("分组不存在");
        }

        // 先移除用户之前的分组绑定关系（确保一个用户只能属于一个分组）
        userGroupMapper.deleteByUserId(userId);

        // 绑定用户到新分组
        UserGroup userGroup = new UserGroup();
        userGroup.setUserId(userId);
        userGroup.setGroupId(groupId);

        return userGroupMapper.insert(userGroup) > 0;
    }

    @Override
    @Transactional
    public boolean removeUserFromGroup(Long userId) {
        if (userId == null) {
            throw new RuntimeException("用户ID不能为空");
        }

        return userGroupMapper.deleteByUserId(userId) > 0;
    }

    @Override
    public List<GroupWithUsersDto> getAllGroupsWithUsers() {
        // 获取所有分组
        List<Group> groups = groupMapper.selectAll();
        if (groups == null || groups.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        // 为每个分组填充用户和智能体信息
        return groups.stream()
                .map(group -> getGroupWithUsers(group.getId()))
                .filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toList());
    }

    /**
     * 为分组绑定智能体
     */
    @Override
    @Transactional
    public boolean bindAgentsToGroup(Long groupId, List<Long> agentIds, Integer status) {
        if (groupId == null) {
            throw new RuntimeException("分组ID不能为空");
        }

        // 校验分组
        if (groupMapper.selectById(groupId) == null) {
            throw new RuntimeException("分组不存在");
        }

        // 删除该分组下所有智能体绑定
        agentGroupMapper.deleteByGroupId(groupId);

        // status = 0 表示不限，不再建立任何绑定记录（查询时直接返回全部智能体）
        if (status != null && status == 0) {
            return true;
        }

        // status = 1 或其他情况：按指定列表绑定
        if (agentIds == null || agentIds.isEmpty()) {
            return true; // 未提供 agentIds，保持清空后状态
        }

        List<Long> finalAgentIds = agentIds;

        // 构造批量插入对象
        java.util.List<com.llm.nlp.entity.integrity.AgentGroup> list = finalAgentIds.stream()
                .distinct()
                .map(aid -> {
                    com.llm.nlp.entity.integrity.AgentGroup ag = new com.llm.nlp.entity.integrity.AgentGroup();
                    ag.setAgentId(aid);
                    ag.setGroupId(groupId);
                    return ag;
                })
                .collect(java.util.stream.Collectors.toList());

        if (!list.isEmpty()) {
            agentGroupMapper.batchInsert(list);
        }

        return true;
    }

    /**
     * 为分组绑定知识库
     */
    @Override
    @Transactional
    public boolean bindKnowledgesToGroup(Long groupId, List<Long> knowledgeIds, Integer bindType) {
        if (groupId == null) {
            throw new RuntimeException("分组ID不能为空");
        }

        // 校验分组
        if (groupMapper.selectById(groupId) == null) {
            throw new RuntimeException("分组不存在");
        }

        // 删除该分组下所有知识库绑定
        csKnowledgeGroupMapper.deleteByGroupId(groupId);

        List<Long> finalKnowledgeIds;
        
        // bindType = 0 表示不限，查出所有知识库进行绑定
        if (bindType != null && bindType == 0) {
            finalKnowledgeIds = csKnowledgeBaseMapper.selectAll(null, null)
                    .stream()
                    .map(kb -> kb.getId())
                    .collect(java.util.stream.Collectors.toList());
        } else {
            // bindType = 1 或其他情况：按指定列表绑定
            if (knowledgeIds == null || knowledgeIds.isEmpty()) {
                return true; // 未提供 knowledgeIds，保持清空后状态
            }
            
            // 校验知识库是否都存在
            List<Long> existingKnowledgeIds = csKnowledgeBaseMapper.selectByIds(knowledgeIds)
                    .stream()
                    .map(kb -> kb.getId())
                    .collect(java.util.stream.Collectors.toList());
            
            // 找出不存在的知识库ID
            List<Long> nonExistentIds = knowledgeIds.stream()
                    .filter(id -> !existingKnowledgeIds.contains(id))
                    .collect(java.util.stream.Collectors.toList());
            
            if (!nonExistentIds.isEmpty()) {
                throw new RuntimeException("以下知识库不存在: " + nonExistentIds);
            }
            
            finalKnowledgeIds = knowledgeIds;
        }

        // 构造批量插入对象
        List<CsKnowledgeGroup> list = finalKnowledgeIds.stream()
                .distinct()
                .map(kid -> {
                    CsKnowledgeGroup kg = new CsKnowledgeGroup();
                    kg.setKnowledgeId(kid);
                    kg.setGroupId(groupId);
                    kg.setCreateTime(java.time.LocalDateTime.now());
                    return kg;
                })
                .collect(java.util.stream.Collectors.toList());

        if (!list.isEmpty()) {
            csKnowledgeGroupMapper.batchInsert(list);
        }

        return true;
    }

    /**
     * 获取分组绑定的知识库列表
     */
    @Override
    public List<KnowledgeBaseDto> getGroupKnowledges(Long groupId) {
        if (groupId == null) {
            throw new RuntimeException("分组ID不能为空");
        }

        // 先查询分组绑定的知识库ID列表
        List<Long> knowledgeIds = csKnowledgeGroupMapper.selectKnowledgeIdsByGroupId(groupId);
        
        if (knowledgeIds == null || knowledgeIds.isEmpty()) {
            return java.util.Collections.emptyList();
        }

        // 根据ID列表查询知识库详细信息
        return csKnowledgeBaseMapper.selectByIds(knowledgeIds);
    }
} 