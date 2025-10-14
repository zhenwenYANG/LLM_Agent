package com.llm.nlp.service.integrity.impl;

import lombok.extern.slf4j.Slf4j;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.neo4j.driver.Result;
import org.neo4j.driver.Session;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 知识图谱检索服务
 * 
 * @Author：gujie
 * @Date：2025/10/13
 * @Description：提供基于Neo4j的智能检索功能，支持父子兄弟节点查询
 */
@Slf4j
@Service
public class KnowledgeGraphSearchService {

    @Autowired
    private Driver neo4jDriver;

    /**
     * 根据关键词搜索最匹配的节点并获取父子兄弟节点
     * 
     * @param keyword 搜索关键词
     * @param minerIds 图谱标识列表（可选，为空时搜索所有图谱）
     * @param parentCount 父节点数量
     * @param childCount 子节点数量
     * @param siblingCount 兄弟节点数量
     * @param limit 匹配节点数量限制
     * @return 搜索结果包含匹配节点及其关联节点
     */
    public Map<String, Object> searchNodesWithRelations(String keyword, List<String> minerIds, 
                                                       int parentCount, int childCount, int siblingCount, int limit) {
        try (Session session = neo4jDriver.session()) {
            log.info("搜索节点及关联关系: keyword={}, minerIds={}, parent={}, child={}, sibling={}, limit={}", 
                    keyword, minerIds, parentCount, childCount, siblingCount, limit);
            
            return session.readTransaction(tx -> {
                // 1. 首先搜索匹配的节点
                StringBuilder searchQueryBuilder = new StringBuilder();
                Map<String, Object> params = new HashMap<>();
                
                searchQueryBuilder.append("MATCH (n) WHERE ");
                
                // 添加minerId过滤条件
                if (minerIds != null && !minerIds.isEmpty()) {
                    searchQueryBuilder.append("n.graph_source IN $minerIds AND ");
                    params.put("minerIds", minerIds);
                }
                
                // 添加关键词搜索条件
                searchQueryBuilder.append("(n.entity_id CONTAINS $keyword OR n.description CONTAINS $keyword) ");
                searchQueryBuilder.append("RETURN n.entity_id as entityId, n.entity_type as entityType, ");
                searchQueryBuilder.append("n.description as description, n.graph_source as graphSource, ");
                searchQueryBuilder.append("CASE ");
                searchQueryBuilder.append("  WHEN n.entity_id CONTAINS $keyword THEN 2 ");
                searchQueryBuilder.append("  WHEN n.description CONTAINS $keyword THEN 1 ");
                searchQueryBuilder.append("  ELSE 0 ");
                searchQueryBuilder.append("END as relevanceScore ");
                searchQueryBuilder.append("ORDER BY relevanceScore DESC, size(n.entity_id) ASC LIMIT $limit");
                
                params.put("keyword", keyword);
                params.put("limit", limit);
                
                Result searchResult = tx.run(searchQueryBuilder.toString(), params);
                List<Map<String, Object>> matchedNodes = searchResult.list(record -> record.asMap());
                
                if (matchedNodes.isEmpty()) {
                    return Map.of(
                        "keyword", keyword,
                        "knowledgeBaseId", minerIds != null ? minerIds : "all",
                        "matchedNodes", Collections.emptyList(),
                        "parentNodes", Collections.emptyList(),
                        "childNodes", Collections.emptyList(),
                        "siblingNodes", Collections.emptyList(),
                        "totalMatched", 0
                    );
                }
                
                // 2. 获取所有匹配节点的关联节点
                Set<Map<String, Object>> allParentNodes = new LinkedHashSet<>();
                Set<Map<String, Object>> allChildNodes = new LinkedHashSet<>();
                Set<Map<String, Object>> allSiblingNodes = new LinkedHashSet<>();
                
                for (Map<String, Object> matchedNode : matchedNodes) {
                    String entityId = (String) matchedNode.get("entityId");
                    String graphSource = (String) matchedNode.get("graphSource");
                    
                    // 获取父节点（指向当前节点的节点）
                    if (parentCount > 0) {
                        String parentQuery = """
                            MATCH (parent)-[r]->(current {entity_id: $entityId, graph_source: $graphSource})
                            WHERE parent.graph_source = $graphSource
                            RETURN DISTINCT parent.entity_id as entityId, parent.entity_type as entityType,
                                   parent.description as description, parent.graph_source as graphSource,
                                   type(r) as relationshipType
                            LIMIT $parentCount
                            """;
                        Result parentResult = tx.run(parentQuery, Map.of(
                            "entityId", entityId,
                            "graphSource", graphSource,
                            "parentCount", parentCount
                        ));
                        parentResult.forEachRemaining(record -> allParentNodes.add(record.asMap()));
                    }
                    
                    // 获取子节点（当前节点指向的节点）
                    if (childCount > 0) {
                        String childQuery = """
                            MATCH (current {entity_id: $entityId, graph_source: $graphSource})-[r]->(child)
                            WHERE child.graph_source = $graphSource
                            RETURN DISTINCT child.entity_id as entityId, child.entity_type as entityType,
                                   child.description as description, child.graph_source as graphSource,
                                   type(r) as relationshipType
                            LIMIT $childCount
                            """;
                        Result childResult = tx.run(childQuery, Map.of(
                            "entityId", entityId,
                            "graphSource", graphSource,
                            "childCount", childCount
                        ));
                        childResult.forEachRemaining(record -> allChildNodes.add(record.asMap()));
                    }
                    
                    // 获取兄弟节点（与当前节点有共同父节点的节点）
                    if (siblingCount > 0) {
                        String siblingQuery = """
                            MATCH (parent)-[]->(current {entity_id: $entityId, graph_source: $graphSource})
                            MATCH (parent)-[r]->(sibling)
                            WHERE parent.graph_source = $graphSource 
                              AND sibling.graph_source = $graphSource
                              AND sibling.entity_id <> $entityId
                            RETURN DISTINCT sibling.entity_id as entityId, sibling.entity_type as entityType,
                                   sibling.description as description, sibling.graph_source as graphSource,
                                   type(r) as relationshipType
                            LIMIT $siblingCount
                            """;
                        Result siblingResult = tx.run(siblingQuery, Map.of(
                            "entityId", entityId,
                            "graphSource", graphSource,
                            "siblingCount", siblingCount
                        ));
                        siblingResult.forEachRemaining(record -> allSiblingNodes.add(record.asMap()));
                    }
                }
                
                return Map.of(
                    "keyword", keyword,
                    "knowledgeBaseId", minerIds != null ? minerIds : "all",
                    "matchedNodes", matchedNodes,
                    "parentNodes", new ArrayList<>(allParentNodes),
                    "childNodes", new ArrayList<>(allChildNodes),
                    "siblingNodes", new ArrayList<>(allSiblingNodes),
                    "totalMatched", matchedNodes.size(),
                    "totalParents", allParentNodes.size(),
                    "totalChildren", allChildNodes.size(),
                    "totalSiblings", allSiblingNodes.size()
                );
            });
            
        } catch (Exception e) {
            log.error("搜索节点及关联关系失败: keyword={}, minerIds={}, error={}", keyword, minerIds, e.getMessage(), e);
            return Map.of("error", "搜索失败: " + e.getMessage());
        }
    }

    /**
     * 根据关键词搜索最匹配的节点（原有方法保留兼容性）
     * 
     * @param keyword 搜索关键词
     * @param minerId 图谱标识（可选，为空时搜索所有图谱）
     * @param limit 返回结果数量限制
     * @return 匹配的节点列表
     */
    public List<Map<String, Object>> searchNodes(String keyword, String minerId, int limit) {
        try (Session session = neo4jDriver.session()) {
            log.info("搜索节点: keyword={}, minerId={}, limit={}", keyword, minerId, limit);
            
            StringBuilder queryBuilder = new StringBuilder();
            queryBuilder.append("MATCH (n) WHERE ");
            
            // 添加minerId过滤条件
            if (minerId != null && !minerId.isEmpty()) {
                queryBuilder.append("n.graph_source = $minerId AND ");
            }
            
            // 添加关键词搜索条件
            queryBuilder.append("(n.entity_id CONTAINS $keyword OR n.description CONTAINS $keyword) ");
            queryBuilder.append("RETURN n.entity_id as entityId, n.entity_type as entityType, ");
            queryBuilder.append("n.description as description, n.graph_source as graphSource, ");
            queryBuilder.append("CASE ");
            queryBuilder.append("  WHEN n.entity_id CONTAINS $keyword THEN 2 ");
            queryBuilder.append("  WHEN n.description CONTAINS $keyword THEN 1 ");
            queryBuilder.append("  ELSE 0 ");
            queryBuilder.append("END as relevanceScore ");
            queryBuilder.append("ORDER BY relevanceScore DESC, size(n.description) ASC ");
            queryBuilder.append("LIMIT $limit");

            Map<String, Object> parameters = new HashMap<>();
            parameters.put("keyword", keyword);
            parameters.put("limit", limit);
            if (minerId != null && !minerId.isEmpty()) {
                parameters.put("minerId", minerId);
            }

            Result result = session.run(queryBuilder.toString(), parameters);
            
            List<Map<String, Object>> nodes = new ArrayList<>();
            while (result.hasNext()) {
                Record record = result.next();
                Map<String, Object> node = new HashMap<>();
                node.put("entityId", record.get("entityId").asString(""));
                node.put("entityType", record.get("entityType").asString(""));
                node.put("description", record.get("description").asString(""));
                node.put("graphSource", record.get("graphSource").asString(""));
                node.put("relevanceScore", record.get("relevanceScore").asInt(0));
                nodes.add(node);
            }
            
            log.info("搜索完成，找到 {} 个匹配节点", nodes.size());
            return nodes;
            
        } catch (Exception e) {
            log.error("搜索节点失败: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }

    /**
     * 获取节点的关联节点（父子级关系）
     * 
     * @param entityId 节点ID
     * @param minerId 图谱标识
     * @param depth 关联深度（1表示直接关联，2表示二度关联，以此类推）
     * @param direction 方向：BOTH-双向，OUT-出度，IN-入度
     * @return 关联节点列表
     */
    public Map<String, Object> getRelatedNodes(String entityId, String minerId, int depth, String direction) {
        try (Session session = neo4jDriver.session()) {
            log.info("获取关联节点: entityId={}, minerId={}, depth={}, direction={}", 
                    entityId, minerId, depth, direction);
            
            // 构建路径查询
            StringBuilder pathPattern = new StringBuilder();
            switch (direction.toUpperCase()) {
                case "OUT":
                    pathPattern.append("-[*1..").append(depth).append("]->");
                    break;
                case "IN":
                    pathPattern.append("<-[*1..").append(depth).append("]-");
                    break;
                case "BOTH":
                default:
                    pathPattern.append("-[*1..").append(depth).append("]-");
                    break;
            }

            String query = String.format("""
                MATCH (start) WHERE start.entity_id = $entityId AND start.graph_source = $minerId
                MATCH path = (start)%s(related)
                WHERE related.graph_source = $minerId AND start <> related
                WITH start, related, relationships(path) as rels, length(path) as pathLength
                RETURN start.entity_id as startEntityId,
                       start.entity_type as startEntityType,
                       start.description as startDescription,
                       related.entity_id as relatedEntityId,
                       related.entity_type as relatedEntityType,
                       related.description as relatedDescription,
                       pathLength,
                       [r in rels | {type: type(r), weight: r.weight, description: r.description}] as relationshipPath
                ORDER BY pathLength ASC, related.entity_id ASC
                """, pathPattern.toString());

            Map<String, Object> parameters = Map.of(
                "entityId", entityId,
                "minerId", minerId
            );

            Result result = session.run(query, parameters);
            
            Map<String, Object> response = new HashMap<>();
            List<Map<String, Object>> relatedNodes = new ArrayList<>();
            Map<String, Object> startNode = null;
            
            while (result.hasNext()) {
                Record record = result.next();
                
                // 设置起始节点信息（只需要一次）
                if (startNode == null) {
                    startNode = new HashMap<>();
                    startNode.put("entityId", record.get("startEntityId").asString(""));
                    startNode.put("entityType", record.get("startEntityType").asString(""));
                    startNode.put("description", record.get("startDescription").asString(""));
                }
                
                // 添加关联节点
                Map<String, Object> relatedNode = new HashMap<>();
                relatedNode.put("entityId", record.get("relatedEntityId").asString(""));
                relatedNode.put("entityType", record.get("relatedEntityType").asString(""));
                relatedNode.put("description", record.get("relatedDescription").asString(""));
                relatedNode.put("pathLength", record.get("pathLength").asInt(0));
                relatedNode.put("relationshipPath", record.get("relationshipPath").asList());
                
                relatedNodes.add(relatedNode);
            }
            
            response.put("startNode", startNode);
            response.put("relatedNodes", relatedNodes);
            response.put("totalCount", relatedNodes.size());
            response.put("minerId", minerId);
            response.put("searchDepth", depth);
            response.put("direction", direction);
            
            log.info("关联节点查询完成，找到 {} 个关联节点", relatedNodes.size());
            return response;
            
        } catch (Exception e) {
            log.error("获取关联节点失败: {}", e.getMessage(), e);
            return Map.of("error", e.getMessage(), "minerId", minerId, "entityId", entityId);
        }
    }

    /**
     * 获取图谱概览信息
     * 
     * @param minerId 图谱标识
     * @return 图谱概览
     */
    public Map<String, Object> getGraphOverview(String minerId) {
        try (Session session = neo4jDriver.session()) {
            String query = """
                MATCH (n) WHERE n.graph_source = $minerId
                WITH count(n) as nodeCount, collect(DISTINCT n.entity_type) as nodeTypes
                MATCH (n1)-[r]->(n2) WHERE n1.graph_source = $minerId AND n2.graph_source = $minerId
                WITH nodeCount, nodeTypes, count(r) as relationshipCount, collect(DISTINCT type(r)) as relationshipTypes
                RETURN nodeCount, nodeTypes, relationshipCount, relationshipTypes
                """;
                
            Result result = session.run(query, Map.of("minerId", minerId));
            
            if (result.hasNext()) {
                Record record = result.next();
                Map<String, Object> overview = new HashMap<>();
                overview.put("minerId", minerId);
                overview.put("nodeCount", record.get("nodeCount").asInt(0));
                overview.put("relationshipCount", record.get("relationshipCount").asInt(0));
                overview.put("nodeTypes", record.get("nodeTypes").asList());
                overview.put("relationshipTypes", record.get("relationshipTypes").asList());
                return overview;
            }
            
            return Map.of("minerId", minerId, "nodeCount", 0, "relationshipCount", 0);
            
        } catch (Exception e) {
            log.error("获取图谱概览失败: {}", e.getMessage(), e);
            return Map.of("error", e.getMessage(), "minerId", minerId);
        }
    }

    /**
     * 获取所有可用的图谱列表
     * 
     * @return 图谱列表
     */
    public List<Map<String, Object>> getAllGraphs() {
        try (Session session = neo4jDriver.session()) {
            String query = """
                MATCH (n) WHERE n.graph_source IS NOT NULL
                WITH n.graph_source as minerId, count(n) as nodeCount, 
                     collect(DISTINCT n.entity_type) as nodeTypes
                RETURN minerId, nodeCount, nodeTypes
                ORDER BY nodeCount DESC
                """;
                
            Result result = session.run(query);
            
            List<Map<String, Object>> graphs = new ArrayList<>();
            while (result.hasNext()) {
                Record record = result.next();
                Map<String, Object> graph = new HashMap<>();
                graph.put("minerId", record.get("minerId").asString(""));
                graph.put("nodeCount", record.get("nodeCount").asInt(0));
                graph.put("nodeTypes", record.get("nodeTypes").asList());
                graphs.add(graph);
            }
            
            log.info("获取图谱列表完成，共 {} 个图谱", graphs.size());
            return graphs;
            
        } catch (Exception e) {
            log.error("获取图谱列表失败: {}", e.getMessage(), e);
            return Collections.emptyList();
        }
    }
}