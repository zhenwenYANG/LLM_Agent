package com.llm.nlp.dto.integrity;

import lombok.Data;

/**
 * Projection DTO for joining `cs_knowledge_file` with `cs_knowledge` to obtain uploader's user id.
 */
@Data
public class KbFileUserDto {
    private Long fileId;
    private Long knowledgeBaseId;
    private String markdownPath;
    private String graphmlPath;
    private String fileName;
    /** content_list_path column */
    private String contentListPath;
    private Long userId;
}


