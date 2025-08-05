package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.CsKnowledgeFile;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CsKnowledgeFileMapper {
    int insert(CsKnowledgeFile file);
    java.util.List<CsKnowledgeFile> selectByKnowledgeBaseId(Long knowledgeBaseId);
    CsKnowledgeFile selectById(Long id);
    int deleteById(Long id);
    /**
     * 更新指定知识库文件的 graphml_path
     */
    int updateGraphmlPath(@Param("id") Long id, @Param("graphmlPath") String graphmlPath);
}
