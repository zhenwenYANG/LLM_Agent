package com.llm.nlp.dto.integrity;

import lombok.Data;
import java.util.List;

/**
 * 分组绑定知识库请求DTO
 */
@Data
public class GroupBindKnowledgeDto {
    
    /**
     * 绑定类型：0-不限（绑定所有知识库），1-指定（绑定指定知识库列表）
     */
    private Integer bindType;
    
    /**
     * 知识库ID列表（当bindType=1时必填）
     */
    private List<Long> knowledgeIds;
}
