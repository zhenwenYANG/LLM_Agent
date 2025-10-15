package com.llm.nlp.dto.vector;

/**
 * 搜索结果DTO，包含文件名信息
 */
public record SearchResultWithFileName(
        Long id,
        Long knowledgeFileId,
        String fileName,
        Integer chunkIndex,
        String contentText,
        Double distance,
        Double rerankScore
) {
}
