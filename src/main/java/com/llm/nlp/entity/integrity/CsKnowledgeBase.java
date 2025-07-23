package com.llm.nlp.entity.integrity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CsKnowledgeBase {
    private Long id;
    /** 知识库名称 */
    private String name;
    /** 嵌入模型，在 cs_provider_model 表中的主键 */
    private Long embedModelId;
    /** 重排模型，在 cs_provider_model 表中的主键 */
    private Long rerankModelId;
    /** API Key */
    private String apiKey;
    /** API Host */
    private String apiHost;
    /** 描述 */
    private String description;
    /** 创建时间 */
    private LocalDateTime createTime;
} 