package com.llm.nlp.entity.integrity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class CsAgent {
    private Long id;
    private String name;
    private String imageUrl;
    private String description;
    private String prompt;
    private Integer isVisible;  // 是否显示：0-显示，1-隐藏
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
} 