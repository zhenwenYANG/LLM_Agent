package com.llm.nlp.service.integrity;

import lombok.extern.slf4j.Slf4j;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.neo4j.driver.Result;
import org.neo4j.driver.Session;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * GraphML导入服务类
 * 
 * @Author：gujie
 * @Date：2025/10/13
 * @Description：负责从MinIO导入GraphML文件到Neo4j
 */
@Slf4j
@Service
public class GraphMLImportService {

    @Autowired
    private Driver neo4jDriver;

    /**
     * 导入GraphML文件到Neo4j
     * 
     * @param graphmlUrl MinIO中的GraphML文件URL
     * @param minerId 唯一标识符（来自cs_knowledge_file表）
     * @return 导入结果
     */
    public Map<String, Object> importGraphML(String graphmlUrl, String minerId) {
        try (Session session = neo4jDriver.session()) {
            log.info("开始导入GraphML文件: {} with minerId: {}", graphmlUrl, minerId);
            
            // 构建导入Cypher语句
            String importQuery = """
                CALL apoc.import.graphml($url, {}) 
                YIELD nodes, relationships 
                WITH nodes, relationships 
                MATCH (n) WHERE n.graph_source IS NULL 
                SET n.graph_source = $minerId, n.import_time = datetime() 
                WITH nodes, relationships, count(n) as updatedNodes
                MATCH ()-[r]->() WHERE r.graph_source IS NULL 
                SET r.graph_source = $minerId 
                RETURN nodes, relationships, updatedNodes, count(r) as updatedRelationships
                """;

            Map<String, Object> parameters = Map.of(
                "url", graphmlUrl,
                "minerId", minerId
            );

            Result result = session.run(importQuery, parameters);
            
            if (result.hasNext()) {
                Record record = result.next();
                Map<String, Object> importResult = new HashMap<>();
                importResult.put("success", true);
                importResult.put("minerId", minerId);
                importResult.put("graphmlUrl", graphmlUrl);
                importResult.put("nodes", record.get("nodes").asInt());
                importResult.put("relationships", record.get("relationships").asInt());
                importResult.put("updatedNodes", record.get("updatedNodes").asInt());
                importResult.put("updatedRelationships", record.get("updatedRelationships").asInt());
                
                log.info("GraphML导入成功: {}", importResult);
                return importResult;
            }
            
            throw new RuntimeException("导入GraphML时未返回结果");
            
        } catch (Exception e) {
            log.error("导入GraphML文件失败: {}", e.getMessage(), e);
            Map<String, Object> errorResult = new HashMap<>();
            errorResult.put("success", false);
            errorResult.put("minerId", minerId);
            errorResult.put("graphmlUrl", graphmlUrl);
            errorResult.put("error", e.getMessage());
            return errorResult;
        }
    }

    /**
     * 检查指定minerId的图谱是否已存在
     * 
     * @param minerId 图谱标识符
     * @return 是否存在
     */
    public boolean isGraphExists(String minerId) {
        try (Session session = neo4jDriver.session()) {
            String checkQuery = "MATCH (n) WHERE n.graph_source = $minerId RETURN count(n) > 0 as exists";
            Result result = session.run(checkQuery, Map.of("minerId", minerId));
            
            if (result.hasNext()) {
                return result.next().get("exists").asBoolean();
            }
            return false;
        } catch (Exception e) {
            log.error("检查图谱是否存在时出错: {}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * 删除指定minerId的图谱数据
     * 
     * @param minerId 图谱标识符
     * @return 删除的节点和关系数量
     */
    public Map<String, Object> deleteGraph(String minerId) {
        try (Session session = neo4jDriver.session()) {
            log.info("开始删除图谱数据: {}", minerId);
            
            String deleteQuery = """
                MATCH (n) WHERE n.graph_source = $minerId 
                WITH count(n) as nodeCount
                MATCH (n) WHERE n.graph_source = $minerId 
                DETACH DELETE n
                RETURN nodeCount
                """;
                
            Result result = session.run(deleteQuery, Map.of("minerId", minerId));
            
            Map<String, Object> deleteResult = new HashMap<>();
            deleteResult.put("success", true);
            deleteResult.put("minerId", minerId);
            
            if (result.hasNext()) {
                deleteResult.put("deletedNodes", result.next().get("nodeCount").asInt());
            }
            
            log.info("图谱数据删除成功: {}", deleteResult);
            return deleteResult;
            
        } catch (Exception e) {
            log.error("删除图谱数据失败: {}", e.getMessage(), e);
            Map<String, Object> errorResult = new HashMap<>();
            errorResult.put("success", false);
            errorResult.put("minerId", minerId);
            errorResult.put("error", e.getMessage());
            return errorResult;
        }
    }

    /**
     * 获取图谱统计信息
     * 
     * @param minerId 图谱标识符
     * @return 统计信息
     */
    public Map<String, Object> getGraphStats(String minerId) {
        try (Session session = neo4jDriver.session()) {
            String statsQuery = """
                MATCH (n) WHERE n.graph_source = $minerId 
                WITH count(n) as nodeCount, collect(DISTINCT n.entity_type) as nodeTypes
                MATCH (n1)-[r]->(n2) WHERE n1.graph_source = $minerId AND n2.graph_source = $minerId
                RETURN nodeCount, nodeTypes, count(r) as relationshipCount
                """;
                
            Result result = session.run(statsQuery, Map.of("minerId", minerId));
            
            if (result.hasNext()) {
                Record record = result.next();
                Map<String, Object> stats = new HashMap<>();
                stats.put("minerId", minerId);
                stats.put("nodeCount", record.get("nodeCount").asInt());
                stats.put("relationshipCount", record.get("relationshipCount").asInt());
                stats.put("nodeTypes", record.get("nodeTypes").asList());
                return stats;
            }
            
            return Map.of("minerId", minerId, "nodeCount", 0, "relationshipCount", 0, "nodeTypes", new String[0]);
            
        } catch (Exception e) {
            log.error("获取图谱统计信息失败: {}", e.getMessage(), e);
            return Map.of("minerId", minerId, "error", e.getMessage());
        }
    }
}
