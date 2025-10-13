package com.llm.nlp.service.integrity;

import com.llm.nlp.dto.integrity.KnowledgeBaseDto;

import java.util.List;

public interface KnowledgeBaseService {

    /**
     * 新增知识库
     * @param knowledgeBaseDto dto
     * @return 错误信息，为 null 表示成功
     */
    String addKnowledgeBase(KnowledgeBaseDto knowledgeBaseDto);

    /**
     * 更新知识库
     * @param knowledgeBaseDto dto
     * @return 错误信息，为 null 表示成功
     */
    String updateKnowledgeBase(KnowledgeBaseDto knowledgeBaseDto);

    /**
     * 删除知识库
     * @param id 主键
     * @return 错误信息，为 null 表示成功
     */
    String deleteKnowledgeBase(Long id);

    /**
     * 查询知识库（可根据名称模糊搜索）
     * @param name 名称
     * @param userId 用户ID
     * @return 列表
     */
    List<KnowledgeBaseDto> getKnowledgeBases(String name, Long userId);

    /**
     * 批量更新排序
     */
    void updateSortBatch(java.util.List<KnowledgeBaseDto> list);
} 