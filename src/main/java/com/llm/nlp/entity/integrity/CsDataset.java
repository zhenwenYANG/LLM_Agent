package com.llm.nlp.entity.integrity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CsDataset {
    private Long id;
    /** 第三方返回的数据集唯一ID */
    private String datasetId;
    /** 项目标识（第三方） */
    private String projectId;
    /** 知识库ID（本系统） */
    private Long knowledgeBaseId;
    /** 文件ID（本系统） */
    private Long fileId;

    private String question;
    private String answer;
    private String cot;
    private String questionLabel;
    private String chunkName;
    private String chunkContent;
    private String model;
    private Boolean confirmed;
    private Double score;
    private String tags;
    private String note;
    private String otherJson;
    private String entitiesJson;
    private String relationsJson;
    private String graphType;
    private String generationSessionId;
    private String keywordsJson;
    private String type;
    private String source;
    private Integer difficulty;

    private LocalDateTime createAt;
    private LocalDateTime updateAt;

    /** 原始完整JSON */
    private String rawJson;
}


