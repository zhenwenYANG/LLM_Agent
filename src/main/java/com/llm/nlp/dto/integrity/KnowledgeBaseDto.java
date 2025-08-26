package com.llm.nlp.dto.integrity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class KnowledgeBaseDto {
    private Long id;
    private String name;

    private Long embedModelId;
    private Long embedProviderId; // 嵌入模型供应商ID
    private String embedProvider; // 嵌入模型所属服务商
    private String embedModelKey; // 嵌入模型的 model_id
    private String embedModelName; // 嵌入模型名称

    private Long rerankModelId;
    private Long rerankProviderId; // 重排模型供应商ID
    private String rerankProvider; // 重排模型所属服务商
    private String rerankModelKey; // 重排模型的 model_id
    private String rerankModelName; // 重排模型名称

    /** 文本分块大小 */
    private Integer chunk;
    /** 分块重叠大小 */
    private Integer overlap;
    private String description;
    /** 排序值 */
    private Integer sort;
    private Long userId;
    /** 关联用户是否为管理员（0-管理员、1-普通用户） */
    private Integer isAdmin;
    private LocalDateTime createTime;
} 