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
    /** 文本分块大小 */
    private Integer chunk;
    /** 分块重叠大小 */
    private Integer overlap;
    /** 描述 */
    private String description;
    /** 排序值 */
    private Integer sort;
    /** 创建人用户ID */
    private Long userId;
    /** 创建时间 */
    private LocalDateTime createTime;
} 