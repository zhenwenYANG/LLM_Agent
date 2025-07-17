package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.Group;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface GroupMapper {
    
    int insert(Group group);
    
    int update(Group group);
    
    int deleteById(Long id);
    
    Group selectById(Long id);
    
    Group selectByGroupName(String groupName);
    
    List<Group> selectAll();
    
    List<Group> selectByPage(@Param("offset") int offset, @Param("limit") int limit);
    
    int count();

    /**
     * 根据ID列表批量查询分组
     * @param ids ID列表
     * @return 分组列表
     */
    List<Group> selectByIds(@Param("ids") List<Long> ids);
} 