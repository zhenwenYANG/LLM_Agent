package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.CsAgent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface CsAgentMapper {
    int insert(CsAgent agent);
    
    int update(CsAgent agent);
    
    int deleteById(Long id);
    
    CsAgent selectById(Long id);
    
    List<CsAgent> selectAll(@Param("name") String name);
    
    Integer checkNameExists(@Param("name") String name, @Param("id") Long id);

    /**
     * 批量根据ID查找智能体
     */
    List<CsAgent> selectByIds(@Param("ids") List<Long> ids);
} 