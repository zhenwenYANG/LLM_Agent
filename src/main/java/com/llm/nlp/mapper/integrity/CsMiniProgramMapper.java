package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.CsMiniProgram;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CsMiniProgramMapper {

    int insert(CsMiniProgram miniProgram);

    int update(CsMiniProgram miniProgram);

    int deleteById(@Param("id") Long id);

    CsMiniProgram selectById(@Param("id") Long id);

    List<CsMiniProgram> selectAll(@Param("name") String name);
} 