package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.CsMcpConfig;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CsMcpConfigMapper {
    int insert(CsMcpConfig csMcpConfig);

    int update(CsMcpConfig csMcpConfig);

    CsMcpConfig selectOne();
} 