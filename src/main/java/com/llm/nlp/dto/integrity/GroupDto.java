package com.llm.nlp.dto.integrity;

import lombok.Data;
import java.util.List;

@Data
public class GroupDto {
    private Long id;
    private String groupName; // 分组名称
    private String groupDescription; // 分组描述
    private List<Long> userIds; // 绑定的用户ID列表

    /**
     * 绑定的智能体ID列表；当 status = 0 时可为空，将自动绑定系统中全部智能体
     */
    private List<Long> agentIds;

    /**
     * 智能体绑定状态：0 表示不限（绑定全部智能体），1 表示按 agentIds 指定绑定
     */
    private Integer status; // 0: 不限  1: 指定
} 