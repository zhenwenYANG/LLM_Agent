package com.llm.nlp.entity.integrity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class UserGroup {
    private Long id;
    private Long userId; // 用户ID
    private Long groupId; // 分组ID
    private LocalDateTime createTime;
} 