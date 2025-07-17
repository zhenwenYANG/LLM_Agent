package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.UserGroup;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface UserGroupMapper {
    
    int insert(UserGroup userGroup);
    
    int deleteById(Long id);
    
    int deleteByUserId(Long userId);
    
    int deleteByGroupId(Long groupId);
    
    int deleteByUserIdAndGroupId(@Param("userId") Long userId, @Param("groupId") Long groupId);
    
    List<UserGroup> selectByUserId(Long userId);
    
    List<UserGroup> selectByGroupId(Long groupId);
    
    List<Long> selectUserIdsByGroupId(Long groupId);
    
    List<Long> selectGroupIdsByUserId(Long userId);
    
    UserGroup selectByUserIdAndGroupId(@Param("userId") Long userId, @Param("groupId") Long groupId);

    /**
     * 查询分组下所有用户信息
     */
    List<com.llm.nlp.dto.integrity.UserWithGroupDto> selectUsersByGroupId(@Param("groupId") Long groupId);
} 