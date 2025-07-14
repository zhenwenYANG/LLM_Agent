package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.dto.integrity.GroupDto;
import com.llm.nlp.dto.integrity.GroupWithUsersDto;
import com.llm.nlp.entity.integrity.Group;
import com.llm.nlp.entity.integrity.UserGroup;
import com.llm.nlp.entity.integrity.User;
import com.llm.nlp.mapper.integrity.GroupMapper;
import com.llm.nlp.mapper.integrity.UserGroupMapper;
import com.llm.nlp.mapper.integrity.UserMapper;
import com.llm.nlp.service.integrity.GroupService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class GroupServiceImpl implements GroupService {
    
    @Autowired
    private GroupMapper groupMapper;
    
    @Autowired
    private UserGroupMapper userGroupMapper;
    
    @Autowired
    private UserMapper userMapper;
    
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
        
        int result = groupMapper.insert(group);
        if (result <= 0) {
            throw new RuntimeException("创建分组失败");
        }
        
        Long groupId = group.getId();
        
        // 绑定用户到分组
        if (groupDto.getUserIds() != null && !groupDto.getUserIds().isEmpty()) {
            bindUsersToGroup(groupId, groupDto.getUserIds());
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
        
        return updateResult;
    }
    
    @Override
    @Transactional
    public boolean deleteGroup(Long id) {
        if (id == null) {
            throw new RuntimeException("分组ID不能为空");
        }
        
        Group group = groupMapper.selectById(id);
        if (group == null) {
            throw new RuntimeException("分组不存在");
        }
        
        // 删除分组前先删除用户绑定关系
        userGroupMapper.deleteByGroupId(id);
        
        return groupMapper.deleteById(id) > 0;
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
    public GroupWithUsersDto getGroupWithUsers(Long groupId) {
        if (groupId == null) {
            throw new RuntimeException("分组ID不能为空");
        }
        
        Group group = groupMapper.selectById(groupId);
        if (group == null) {
            throw new RuntimeException("分组不存在");
        }
        
        GroupWithUsersDto dto = new GroupWithUsersDto();
        dto.setId(group.getId());
        dto.setGroupName(group.getGroupName());
        dto.setGroupDescription(group.getGroupDescription());
        dto.setCreateTime(group.getCreateTime());
        dto.setUpdateTime(group.getUpdateTime());
        
        // 获取分组下的用户列表
        List<User> users = userMapper.selectByGroupId(groupId);
        List<GroupWithUsersDto.UserInfo> userInfoList = new ArrayList<>();
        
        for (User user : users) {
            GroupWithUsersDto.UserInfo userInfo = new GroupWithUsersDto.UserInfo();
            userInfo.setId(user.getId());
            userInfo.setUsername(user.getUsername());
            userInfo.setEmail(user.getEmail());
            userInfo.setPhone(user.getPhone());
            userInfo.setStatus(user.getStatus());
            userInfo.setIsAdmin(user.getIsAdmin());
            userInfoList.add(userInfo);
        }
        
        dto.setUsers(userInfoList);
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
} 