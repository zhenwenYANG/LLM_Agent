package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.entity.integrity.CsKnowledgeFile;
import com.llm.nlp.mapper.integrity.CsKnowledgeFileMapper;
import com.llm.nlp.service.integrity.GraphMLImportService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Neo4j GraphML导入定时任务
 * 
 * @Author：gujie
 * @Date：2025/10/13
 * @Description：定时从cs_knowledge_file表读取GraphML文件并导入到Neo4j
 */
@Slf4j
@Component
public class Neo4jImportScheduler {

    @Resource
    private CsKnowledgeFileMapper knowledgeFileMapper;

    @Resource
    private GraphMLImportService graphMLImportService;
    
    @Resource
    private KnowledgeGraphSearchService knowledgeGraphSearchService;

    /**
     * 定时任务：每5分钟检查一次需要导入的GraphML文件
     * 只导入尚未导入到Neo4j的文件（限制在24小时内创建的文件）
     */
    @Scheduled(fixedRate = 300000) // 5分钟执行一次
    public void importGraphMLToNeo4j() {
        try {
            log.info("开始执行Neo4j GraphML导入定时任务（仅处理24小时内的文件）...");
            
            // 查询24小时内有GraphML路径的文件
            List<CsKnowledgeFile> graphmlFiles = knowledgeFileMapper.selectAllWithGraphmlPath();
            
            if (graphmlFiles.isEmpty()) {
                log.info("暂无需要导入的GraphML文件（24小时内）");
                return;
            }
            
            log.info("找到 {} 个GraphML文件需要检查导入状态（24小时内）", graphmlFiles.size());
            
            int importedCount = 0;
            int skippedCount = 0;
            int errorCount = 0;
            
            for (CsKnowledgeFile file : graphmlFiles) {
                try {
                    String minerId = file.getMinerId();
                    String graphmlPath = file.getGraphmlPath();
                    
                    // 检查该图谱是否已经存在于Neo4j中
                    if (graphMLImportService.isGraphExists(minerId)) {
                        log.debug("图谱 {} 已存在，跳过导入", minerId);
                        skippedCount++;
                        continue;
                    }
                    
                    log.info("开始导入GraphML文件: minerId={}, path={}", minerId, graphmlPath);
                    
                    // 导入GraphML到Neo4j
                    Map<String, Object> result = graphMLImportService.importGraphML(graphmlPath, minerId);
                    
                    if ((Boolean) result.get("success")) {
                        log.info("GraphML文件导入成功: minerId={}, 节点数={}, 关系数={}", 
                                minerId, result.get("nodes"), result.get("relationships"));
                        importedCount++;
                        
                        // ✅ 定时任务：导入成功后，立即预计算文本向量（确保语义搜索可用）
                        try {
                            log.info("定时任务 - 开始为知识库 {} 预计算文本向量...", minerId);
                            Map<String, Object> embeddingResult = knowledgeGraphSearchService.precomputeTextEmbeddingsForMiner(minerId);
                            
                            if ((Boolean) embeddingResult.getOrDefault("success", false)) {
                                log.info("定时任务 - 文本向量预计算成功: minerId={}, 已存在向量={}, 新增向量={}, 缺失节点={}", 
                                        minerId, 
                                        embeddingResult.get("alreadyEmbedded"),
                                        embeddingResult.get("newlyEmbedded"),
                                        embeddingResult.get("totalMissingBefore"));
                            } else {
                                log.warn("定时任务 - 文本向量预计算失败: minerId={}, error={}", minerId, embeddingResult.get("error"));
                            }
                        } catch (Exception embeddingEx) {
                            log.error("定时任务 - 预计算文本向量时发生异常: minerId={}, error={}", minerId, embeddingEx.getMessage(), embeddingEx);
                            // 向量预计算失败不影响导入状态，仅记录日志
                        }
                        
                        // 更新数据库状态为成功
                        knowledgeFileMapper.updateNeo4jStatusById(file.getId(), 1);
                    } else {
                        log.error("GraphML文件导入失败: minerId={}, error={}", 
                                minerId, result.get("error"));
                        errorCount++;
                        // 更新数据库状态为失败
                        knowledgeFileMapper.updateNeo4jStatusById(file.getId(), 2);
                    }
                    
                } catch (Exception e) {
                    log.error("处理GraphML文件时发生异常: minerId={}, error={}", 
                            file.getMinerId(), e.getMessage(), e);
                    errorCount++;
                    // 更新数据库状态为失败
                    knowledgeFileMapper.updateNeo4jStatusById(file.getId(), 2);
                }
                
                // 添加小延迟，避免对Neo4j造成过大压力
                Thread.sleep(1000);
            }
            
            log.info("Neo4j GraphML导入定时任务完成: 成功导入={}, 跳过={}, 失败={}", 
                    importedCount, skippedCount, errorCount);
                    
        } catch (Exception e) {
            log.error("Neo4j GraphML导入定时任务执行失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 定时任务：每天凌晨2点执行图谱统计和清理任务（处理24小时内的文件）
     */
//    @Scheduled(cron = "0 0 2 * * ?")
    public void generateGraphStatistics() {
        try {
            log.info("开始执行Neo4j图谱统计任务（24小时内的文件）...");
            
            List<CsKnowledgeFile> graphmlFiles = knowledgeFileMapper.selectAllWithGraphmlPath();
            
            for (CsKnowledgeFile file : graphmlFiles) {
                String minerId = file.getMinerId();
                Map<String, Object> stats = graphMLImportService.getGraphStats(minerId);
                
                if (stats.containsKey("nodeCount")) {
                    log.info("图谱统计 - minerId: {}, 节点数: {}, 关系数: {}, 节点类型: {}", 
                            minerId, stats.get("nodeCount"), stats.get("relationshipCount"), 
                            stats.get("nodeTypes"));
                }
            }
            
            log.info("Neo4j图谱统计任务完成");
            
        } catch (Exception e) {
            log.error("Neo4j图谱统计任务执行失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 手动触发指定minerId的GraphML导入（用于测试或手动重新导入）
     * 
     * @param minerId 指定的minerId
     * @return 导入结果
     */
    public Map<String, Object> manualImport(String minerId) {
        try {
            CsKnowledgeFile file = knowledgeFileMapper.selectByMinerId(minerId);
            if (file == null || file.getGraphmlPath() == null || file.getGraphmlPath().isEmpty()) {
                return Map.of("success", false, "error", "找不到对应的GraphML文件");
            }
            
            // 如果图谱已存在，先删除再导入
            if (graphMLImportService.isGraphExists(minerId)) {
                log.info("图谱已存在，先删除再导入: {}", minerId);
                graphMLImportService.deleteGraph(minerId);
            }
            
            return graphMLImportService.importGraphML(file.getGraphmlPath(), minerId);
            
        } catch (Exception e) {
            log.error("手动导入GraphML失败: minerId={}, error={}", minerId, e.getMessage(), e);
            return Map.of("success", false, "error", e.getMessage());
        }
    }
}
