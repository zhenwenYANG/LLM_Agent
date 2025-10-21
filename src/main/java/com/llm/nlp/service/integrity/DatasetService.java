package com.llm.nlp.service.integrity;

import com.llm.nlp.entity.integrity.CsDataset;

import java.util.List;
import java.util.Map;

public interface DatasetService {
    /**
     * 查询并缓存指定知识库与文件对应的数据集列表。
     * 先查库，无则调用第三方接口获取，并持久化。
     */
    List<CsDataset> listDatasets(Long knowledgeBaseId, Long fileId);

    /**
     * 直接触发从第三方同步并返回最新列表（用于手动刷新）。
     */
    List<CsDataset> refreshFromRemote(Long knowledgeBaseId, Long fileId);

    /**
     * 本地分页查询。若本地无数据则先全量同步，再分页查询本地数据。
     */
    Map<String, Object> listDatasets(Long knowledgeBaseId, Long fileId, int page, int pageSize);

    /**
     * 更新指定数据集记录的 question 与 answer（并联动更新哈希）。
     */
    boolean updateQuestionAndAnswer(Long id, String question, String answer);
}


