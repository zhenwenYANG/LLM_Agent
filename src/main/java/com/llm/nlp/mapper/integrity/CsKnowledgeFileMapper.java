package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.CsKnowledgeFile;
import com.llm.nlp.dto.integrity.KbFileUserDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CsKnowledgeFileMapper {
    int insert(CsKnowledgeFile file);
    java.util.List<CsKnowledgeFile> selectByKnowledgeBaseId(Long knowledgeBaseId);
    CsKnowledgeFile selectById(Long id);
    int deleteById(Long id);
    /**
     * 更新指定知识库文件的 graphml_path
     */
    int updateGraphmlPath(@Param("id") Long id, @Param("graphmlPath") String graphmlPath);

    /** 根据 miner_id 查询记录 */
    CsKnowledgeFile selectByMinerId(@Param("minerId") String minerId);

    /**
     * 根据主键更新第三方结果路径字段
     */
    int updateMinerPathsById(@Param("id") Long id,
                             @Param("pdfLayoutPath") String pdfLayoutPath,
                             @Param("contentBlockPath") String contentBlockPath,
                             @Param("enhanceLayoutPath") String enhanceLayoutPath,
                             @Param("contentListPath") String contentListPath,
                             @Param("markdownPath") String markdownPath);

    /** 更新 miner_id */
    int updateMinerIdById(@Param("id") Long id, @Param("minerId") String minerId);

    /**
     * 统计1小时内仍未填充第三方结果路径的记录数（认为处于处理中）
     */
    int countInFlightWithin1h(@Param("thresholdTime") java.time.LocalDateTime thresholdTime);

    /**
     * 查询1小时内仍未填充第三方结果路径的记录（认为处于处理中）
     */
    java.util.List<CsKnowledgeFile> selectPendingWithin24h(@Param("thresholdTime") java.time.LocalDateTime thresholdTime);

    /**
     * 根据ID列表批量查询文件信息
     */
    java.util.List<CsKnowledgeFile> selectByIds(@Param("ids") java.util.List<Long> ids);

    /**
     * 根据 minerId 列表批量查询文件信息及关联的知识库信息
     */
    java.util.List<java.util.Map<String, Object>> selectFileAndKbByMinerIds(@Param("minerIds") java.util.List<String> minerIds);

    /**
     * 查询 markdown_path 不为空且 graphml_path 为空的记录，并关联知识库拿到 user_id。
     */
    KbFileUserDto selectNeedGraphByMarkdown(@Param("thresholdTime") java.time.LocalDateTime thresholdTime);

    /**
     * 统计最近1小时内 graphml_path 仍为空或为 track_id（upload_%）的记录数
     */
    int countGraphmlPendingWithin1h(@Param("thresholdTime") java.time.LocalDateTime thresholdTime);

    /**
     * 查询 markdown_path 不为空的文件列表（用于向量化计划任务）
     */
    java.util.List<CsKnowledgeFile> selectAllWithMarkdown();

    /**
     * 查询最近1小时内 content_list_path 与 markdown_path 均不为空，且 graphml_path 为空或非 http 地址（未上传过）的首条记录
     */
    KbFileUserDto selectNeedBuildGraph(@Param("thresholdTime") java.time.LocalDateTime thresholdTime);

    /**
     * 查询最近1小时内 graphml_path 不为空且不以 "http" 开头（表示存储的是 jobId）的首条记录
     */
    KbFileUserDto selectNeedDownloadGraph(@Param("thresholdTime") java.time.LocalDateTime thresholdTime);

    /**
     * 查询所有有GraphML路径的文件记录（用于Neo4j导入）
     */
    java.util.List<CsKnowledgeFile> selectAllWithGraphmlPath();

    /** 更新 Neo4j 上传状态：0待入库 1成功 2失败 */
    int updateNeo4jStatusById(@Param("id") Long id, @Param("neo4jStatus") Integer neo4jStatus);
}
