package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.CsConfig;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CsConfigMapper {
    int insert(CsConfig csConfig);
    
    int update(CsConfig csConfig);
    
    CsConfig selectOne();
} 