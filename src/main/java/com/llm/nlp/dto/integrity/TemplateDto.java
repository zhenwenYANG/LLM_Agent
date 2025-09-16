package com.llm.nlp.dto.integrity;

import lombok.Data;

@Data
public class TemplateDto {
    private Long id;
    private String templateType;
    private String templateName;
    private String templateDesc;
    /** 模板分类 */
    private String category;
    /** JSON 数组字符串 */
    private String tags;
    private String templateLink;
    // 头像地址
    private String avatarUrl;
    // 提示词内容
    private String promptText;
    private Integer createdBy;
    private Integer isEnabled;
    private Double fileSize;
    // 展示用：创建人名称
    private String createdByName;
    private String createTime;
    private String updateTime;
}


