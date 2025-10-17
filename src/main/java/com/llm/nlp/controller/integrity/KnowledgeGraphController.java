package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.entity.integrity.CsKnowledgeFile;
import com.llm.nlp.mapper.integrity.CsKnowledgeFileMapper;
import com.llm.nlp.service.integrity.impl.KnowledgeGraphSearchService;
import com.llm.nlp.service.integrity.impl.Neo4jImportScheduler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 知识图谱检索控制器
 * 
 * @Author：gujie
 * @Date：2025/10/13
 * @Description：提供知识图谱的搜索和导入管理接口
 */
@Slf4j
@RestController
@RequestMapping("/api/integrity/knowledge-graph")
public class KnowledgeGraphController {

    @Autowired
    private KnowledgeGraphSearchService searchService;

    @Autowired
    private Neo4jImportScheduler importScheduler;

    @Autowired
    private CsKnowledgeFileMapper knowledgeFileMapper;

    /**
     * 通过文件ID获取minerId（保留兼容性）
     */
    private String getMinerIdByFileId(Long fileId) {
        if (fileId == null) {
            return null;
        }
        CsKnowledgeFile file = knowledgeFileMapper.selectById(fileId);
        return file != null ? file.getMinerId() : null;
    }

    /**
     * 搜索知识图谱节点并获取关联的父子兄弟节点
     * 
     * @param keyword 搜索关键词
     * @param fileId 文件ID（可选，对应cs_knowledge_file表的id）
     * @param parentCount 返回父节点数量（默认3）
     * @param childCount 返回子节点数量（默认3）
     * @param siblingCount 返回兄弟节点数量（默认3）
     * @param limit 匹配节点数量限制（默认5）
     * @return 匹配的节点及其父子兄弟节点
     */
    @GetMapping("/search-with-relations")
    public ApiResult<Map<String, Object>> searchNodesWithRelations(
            @RequestParam String keyword,
            @RequestParam(required = false) Long fileId,
            @RequestParam(defaultValue = "3") int parentCount,
            @RequestParam(defaultValue = "3") int childCount,
            @RequestParam(defaultValue = "3") int siblingCount,
            @RequestParam(defaultValue = "5") int limit) {
        
        try {
            // 限制参数范围
            parentCount = Math.max(0, Math.min(parentCount, 10));
            childCount = Math.max(0, Math.min(childCount, 10));
            siblingCount = Math.max(0, Math.min(siblingCount, 10));
            limit = Math.max(1, Math.min(limit, 20));
            
            // 通过文件ID获取minerId
            String minerId = getMinerIdByFileId(fileId);
            if (fileId != null && minerId == null) {
                return ApiResult.error("文件ID不存在或未找到对应的图谱数据");
            }
            
            // 调用Service层，传入单个minerId（如果有的话）
            List<String> minerIds = minerId != null ? List.of(minerId) : null;
            Map<String, Object> results = searchService.searchNodesWithRelations(
                keyword, minerIds, parentCount, childCount, siblingCount, limit);
            
            return ApiResult.success(results);
            
        } catch (Exception e) {
            log.error("搜索知识图谱节点失败: keyword={}, fileId={}, error={}", 
                    keyword, fileId, e.getMessage(), e);
            return ApiResult.error("搜索失败: " + e.getMessage());
        }
    }

    /**
     * 获取节点的关联节点（父子级关系）
     * 
     * @param entityId 节点ID
     * @param fileId 文件ID（对应cs_knowledge_file表的id）
     * @param depth 关联深度（1-5，默认2）
     * @param direction 方向（BOTH/OUT/IN，默认BOTH）
     * @return 关联节点信息
     */
    @GetMapping("/related-nodes")
    public ApiResult<Map<String, Object>> getRelatedNodes(
            @RequestParam String entityId,
            @RequestParam Long fileId,
            @RequestParam(defaultValue = "2") int depth,
            @RequestParam(defaultValue = "BOTH") String direction) {
        
        try {
            // 限制深度范围
            if (depth > 5) {
                depth = 5;
            }
            if (depth < 1) {
                depth = 1;
            }
            
            // 验证方向参数
            if (!List.of("BOTH", "OUT", "IN").contains(direction.toUpperCase())) {
                return ApiResult.error("无效的方向参数，支持：BOTH、OUT、IN");
            }
            
            // 通过fileId获取minerId
            String minerId = getMinerIdByFileId(fileId);
            if (minerId == null) {
                return ApiResult.error("文件ID不存在或未找到对应的图谱数据");
            }
            
            Map<String, Object> results = searchService.getRelatedNodes(entityId, minerId, depth, direction);
            
            if (results.containsKey("error")) {
                return ApiResult.error(results.get("error").toString());
            }
            
            return ApiResult.success(results);
            
        } catch (Exception e) {
            log.error("获取关联节点失败: entityId={}, fileId={}, error={}", entityId, fileId, e.getMessage(), e);
            return ApiResult.error("获取关联节点失败: " + e.getMessage());
        }
    }

    /**
     * 获取图谱概览信息
     * 
     * @param fileId 文件ID（对应cs_knowledge_file表的id）
     * @return 图谱概览
     */
    @GetMapping("/overview")
    public ApiResult<Map<String, Object>> getGraphOverview(@RequestParam Long fileId) {
        
        try {
            // 通过fileId获取minerId
            String minerId = getMinerIdByFileId(fileId);
            if (minerId == null) {
                return ApiResult.error("文件ID不存在或未找到对应的图谱数据");
            }
            
            Map<String, Object> overview = searchService.getGraphOverview(minerId);
            
            if (overview.containsKey("error")) {
                return ApiResult.error(overview.get("error").toString());
            }
            
            return ApiResult.success(overview);
            
        } catch (Exception e) {
            log.error("获取图谱概览失败: fileId={}, error={}", fileId, e.getMessage(), e);
            return ApiResult.error("获取图谱概览失败: " + e.getMessage());
        }
    }

    /**
     * 获取所有可用图谱列表
     * 
     * @return 图谱列表
     */
    @GetMapping("/graphs")
    public ApiResult<List<Map<String, Object>>> getAllGraphs() {
        
        try {
            List<Map<String, Object>> graphs = searchService.getAllGraphs();
            return ApiResult.success(graphs);
            
        } catch (Exception e) {
            log.error("获取图谱列表失败: error={}", e.getMessage(), e);
            return ApiResult.error("获取图谱列表失败: " + e.getMessage());
        }
    }

    /**
     * 手动导入指定GraphML文件
     * 
     * @param fileId 文件ID（对应cs_knowledge_file表的id）
     * @return 导入结果
     */
    @PostMapping("/import")
    public ApiResult<Map<String, Object>> manualImport(@RequestParam Long fileId) {
        
        try {
            // 通过fileId获取minerId
            String minerId = getMinerIdByFileId(fileId);
            if (minerId == null) {
                return ApiResult.error("文件ID不存在或未找到对应的图谱数据");
            }
            
            Map<String, Object> result = importScheduler.manualImport(minerId);
            
            if ((Boolean) result.get("success")) {
                // 导入成功后，同步预计算文本向量，加速后续检索
                Map<String, Object> embeddingStats = searchService.precomputeTextEmbeddingsForMiner(minerId);
                // 标记 Neo4j 上传状态为 SUCCESS
                try {
                    knowledgeFileMapper.updateNeo4jStatusById(fileId, 1);
                } catch (Exception ignore) {
                    log.warn("更新Neo4j状态为SUCCESS失败: fileId={}", fileId);
                }
                return ApiResult.success(result);
            } else {
                // 标记 Neo4j 上传状态为 FAIL
                try {
                    knowledgeFileMapper.updateNeo4jStatusById(fileId, 2);
                } catch (Exception ignore) {
                    log.warn("更新Neo4j状态为FAIL失败: fileId={}", fileId);
                }
                return ApiResult.error(result.get("error").toString());
            }
            
        } catch (Exception e) {
            // 标记 Neo4j 上传状态为 FAIL（异常）
            try {
                knowledgeFileMapper.updateNeo4jStatusById(fileId, 2);
            } catch (Exception ignore) {
                log.warn("异常时更新Neo4j状态为FAIL失败: fileId={}", fileId);
            }
            log.error("手动导入GraphML失败: fileId={}, error={}", fileId, e.getMessage(), e);
            return ApiResult.error("导入失败: " + e.getMessage());
        }
    }

    /**
     * 智能问答接口
     * 
     * @param question 用户问题
     * @param fileId 文件ID（可选，对应cs_knowledge_file表的id）
     * @param maxResults 最大返回结果数（默认5）
     * @return 问答结果
     */
    @PostMapping("/qa")
    public ApiResult<Map<String, Object>> intelligentQA(
            @RequestParam String question,
            @RequestParam(required = false) Long fileId,
            @RequestParam(defaultValue = "5") int maxResults) {
        
        try {
            // 限制最大返回数量
            if (maxResults > 20) {
                maxResults = 20;
            }
            if (maxResults < 1) {
                maxResults = 1;
            }
            
            // 通过fileId获取minerId
            String minerId = getMinerIdByFileId(fileId);
            if (fileId != null && minerId == null) {
                return ApiResult.error("文件ID不存在或未找到对应的图谱数据");
            }
            
            // 1. 先搜索相关节点
            List<Map<String, Object>> relatedNodes = searchService.searchNodes(question, minerId, maxResults);
            
            Map<String, Object> qaResult = Map.of(
                "question", question,
                "fileId", fileId != null ? fileId : "all",
                "minerId", minerId != null ? minerId : "all",
                "relatedNodes", relatedNodes,
                "totalFound", relatedNodes.size(),
                "searchType", "semantic_match"
            );
            
            return ApiResult.success(qaResult);
            
        } catch (Exception e) {
            log.error("智能问答失败: question={}, fileId={}, error={}", question, fileId, e.getMessage(), e);
            return ApiResult.error("智能问答失败: " + e.getMessage());
        }
    }

    // ========================= 基于Neo4j GDS的语义搜索接口 =========================

    /**
     * 一体化语义搜索接口 - 自动处理投影创建、搜索、关联节点查询和清理
     * 
     * @param queryText 查询文本
     * @param knowledgeBaseId 知识库ID（可选；为空表示查询所有知识库下的文件）
     * @param limit 返回结果数量限制（默认5，最大20）
     * @param threshold 相似度阈值（默认0.5，范围0-1）
     * @param dimension 嵌入向量维度（默认128，范围32-512）
     * @param parentCount 父节点数量（默认3）
     * @param childCount 子节点数量（默认3）
     * @param siblingCount 兄弟节点数量（默认3）
     * @return 语义搜索结果包含匹配节点及其关联节点
     */
    @GetMapping("/semantic-search")
    public ApiResult<Map<String, Object>> semanticSearch(
            @RequestParam String queryText,
            @RequestParam(required = false) Long knowledgeBaseId,
            @RequestParam(defaultValue = "5") int limit,
            @RequestParam(defaultValue = "0.5") double threshold,
            @RequestParam(defaultValue = "128") int dimension,
            @RequestParam(defaultValue = "3") int parentCount,
            @RequestParam(defaultValue = "3") int childCount,
            @RequestParam(defaultValue = "3") int siblingCount) {
        
        try {
            // 参数验证
            if (queryText == null || queryText.trim().isEmpty()) {
                return ApiResult.error("查询文本不能为空");
            }
            
            // 限制参数范围
            limit = Math.max(1, Math.min(limit, 20));
            threshold = Math.max(0.0, Math.min(threshold, 1.0));
            dimension = Math.max(32, Math.min(dimension, 128));
            parentCount = Math.max(0, Math.min(parentCount, 10));
            childCount = Math.max(0, Math.min(childCount, 10));
            siblingCount = Math.max(0, Math.min(siblingCount, 10));
            
            // 如果传入knowledgeBaseId，则查询该知识库下所有文件对应的 minerId；否则查询全库
            List<String> minerIds = null;
            if (knowledgeBaseId != null) {
                List<CsKnowledgeFile> files = knowledgeFileMapper.selectByKnowledgeBaseId(knowledgeBaseId);
                minerIds = files.stream()
                    .map(CsKnowledgeFile::getMinerId)
                    .filter(minerId -> minerId != null && !minerId.isBlank())
                    .distinct()
                    .toList();

                if (minerIds.isEmpty()) {
                    return ApiResult.error("该知识库下暂无有效图谱数据");
                }
            }
            
            Map<String, Object> result = searchService.oneStepSemanticSearchWithRelations(
                queryText, minerIds, limit, threshold, dimension, parentCount, childCount, siblingCount);
            
            return ApiResult.success(result);
            
        } catch (Exception e) {
            log.error("一体化语义搜索失败: queryText={}, knowledgeBaseId={}, error={}", 
                    queryText, knowledgeBaseId, e.getMessage(), e);
            return ApiResult.error("一体化语义搜索失败: " + e.getMessage());
        }
    }
}
