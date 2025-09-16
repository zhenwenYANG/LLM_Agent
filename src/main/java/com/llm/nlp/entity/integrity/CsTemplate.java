package com.llm.nlp.entity.integrity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CsTemplate {
    private Long id;
    private String templateType;
    private String templateName;
    private String templateDesc;
    /** 模板分类 */
    private String category;
    /**
     * JSON 数组字符串，例如: ["tag1","tag2"]
     */
    private String tags;
    private String templateLink;
    /** 头像地址 */
    private String avatarUrl;
    /** 提示词内容 */
    private String promptText;
    private Integer createdBy;
    private LocalDateTime createdTime;
    private LocalDateTime updatedTime;
    /** 0-启用，1-禁用 */
    private Integer isEnabled;
    /** 文件大小（单位：KB） */
    private Double fileSize;
}


