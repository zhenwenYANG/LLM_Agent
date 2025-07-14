package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface UserMapper {
    
    int insert(User user);
    
    int update(User user);
    
    int deleteById(Long id);
    
    User selectById(Long id);
    
    User selectByUsername(String username);
    
    List<User> selectAll();
    
    List<User> selectByPage(@Param("offset") int offset, @Param("limit") int limit);
    
    int count();
    
    List<User> selectByGroupId(Long groupId);
} 