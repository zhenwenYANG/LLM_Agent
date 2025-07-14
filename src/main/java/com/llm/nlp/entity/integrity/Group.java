package com.llm.nlp.entity.integrity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Group {
    private Long id;
    private String groupName; // 分组名称
    private String groupDescription; // 分组描述
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
} 