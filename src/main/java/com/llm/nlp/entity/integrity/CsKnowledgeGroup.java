package com.llm.nlp.entity.integrity;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 分组与知识库绑定关系表
 */
@Data
public class CsKnowledgeGroup {
    
    /**
     * 主键ID
     */
    private Long id;
    
    /**
     * 知识库ID
     */
    private Long knowledgeId;
    
    /**
     * 分组ID
     */
    private Long groupId;
    
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
