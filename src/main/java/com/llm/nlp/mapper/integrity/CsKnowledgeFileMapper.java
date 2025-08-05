package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.CsKnowledgeFile;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CsKnowledgeFileMapper {
    int insert(CsKnowledgeFile file);
    java.util.List<CsKnowledgeFile> selectByKnowledgeBaseId(Long knowledgeBaseId);
    CsKnowledgeFile selectById(Long id);
    int deleteById(Long id);
} 