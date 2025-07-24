package com.llm.nlp.entity.integrity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Group {
    private Long id;
    private String groupName; // 分组名称
    private String groupDescription; // 分组描述

    /**
     * 智能体绑定状态：0 表示不限（绑定全部智能体），1 表示按指定智能体绑定
     */
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}