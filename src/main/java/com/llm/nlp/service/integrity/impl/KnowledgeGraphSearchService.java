                                                                                                                                                                                                                                                                                                                                        package com.llm.nlp.service.integrity.impl;

import lombok.extern.slf4j.Slf4j;
import org.neo4j.driver.Driver;
import org.neo4j.driver.Record;
import org.neo4j.driver.Result;
import org.neo4j.driver.Session;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.stream.Collectors;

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

    @Value("${vector.embedding.endpoint}")
    private String embeddingEndpoint;
    
    @Value("${vector.embedding.model}")
    private String embeddingModel;
    
    @Value("${vector.embedding.api-key}")
    private String embeddingApiKey;
    
    @Value("${vector.embedding.dimension}")
    private int defaultEmbeddingDimension;

    private final RestTemplate restTemplate = new RestTemplate();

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

    // ========================= 基于Neo4j GDS的语义搜索功能 =========================

    /**
     * 一体化语义搜索接口 - 自动处理投影创建、搜索、关联节点查询和清理
     * 
     * @param queryText 查询文本
     * @param minerIds 图谱标识列表（可选，为空时搜索所有图谱）
     * @param limit 返回结果数量限制
     * @param similarityThreshold 相似度阈值，默认0.5
     * @param embeddingDimension 嵌入向量维度，默认128
     * @param parentCount 父节点数量
     * @param childCount 子节点数量
     * @param siblingCount 兄弟节点数量
     * @return 语义搜索结果包含匹配节点及其关联节点
     */
    public Map<String, Object> oneStepSemanticSearchWithRelations(String queryText, List<String> minerIds, 
                                                                int limit, double similarityThreshold, int embeddingDimension,
                                                                int parentCount, int childCount, int siblingCount) {
        String projectionName = null;
        try (Session session = neo4jDriver.session()) {
            log.info("一体化语义搜索(含关联): queryText={}, minerIds={}, limit={}, threshold={}, dimension={}, parent={}, child={}, sibling={}", 
                    queryText, minerIds, limit, similarityThreshold, embeddingDimension, parentCount, childCount, siblingCount);
            
            // 1. 首先尝试获取查询向量（使用与FastRP相同的维度）
            List<Double> queryEmbedding = generateQueryEmbedding(queryText, embeddingDimension);
            if (queryEmbedding == null || queryEmbedding.isEmpty()) {
                log.warn("无法生成查询向量，回退到关键词搜索");
                return searchNodesWithRelationsKeywordFallback(queryText, minerIds, parentCount, childCount, siblingCount, limit);
            }
            
            // 1.1 优先走“文本嵌入”语义搜索：
            // 始终对缺失向量的节点做一次懒向量化（仅首次生成，写入 n.textEmbedding），后续直接复用。
            ensureNodeTextEmbeddings(session, minerIds, embeddingDimension, 1000);
            
            StringBuilder directQuery = new StringBuilder();
            directQuery.append("MATCH (n) WHERE n.graph_source IS NOT NULL ");
            if (minerIds != null && !minerIds.isEmpty()) {
                directQuery.append("AND n.graph_source IN $minerIds ");
            }
            directQuery.append("AND n.textEmbedding IS NOT NULL ");
            directQuery.append("WITH n, gds.similarity.cosine(n.textEmbedding, $queryEmbedding) AS cosineSimilarity ");
            directQuery.append("WHERE cosineSimilarity >= $threshold ");
            directQuery.append("RETURN n.entity_id as entityId, n.entity_type as entityType, n.description as description, n.graph_source as graphSource, cosineSimilarity as similarity ");
            directQuery.append("ORDER BY similarity DESC LIMIT $limit");

            Map<String, Object> directParams = new HashMap<>();
            directParams.put("queryEmbedding", queryEmbedding);
            directParams.put("threshold", similarityThreshold);
            directParams.put("limit", limit);
            if (minerIds != null && !minerIds.isEmpty()) {
                directParams.put("minerIds", minerIds);
            }

            Result directResult = session.run(directQuery.toString(), directParams);
            List<Map<String, Object>> directSemanticResults = directResult.list(record -> {
                Map<String, Object> map = new HashMap<>(record.asMap());
                map.put("searchType", "semantic_text");
                return map;
            });

            if (!directSemanticResults.isEmpty()) {
                // 直接使用文本嵌入语义结果，获取关联关系并返回
                Set<Map<String, Object>> allParentNodes = new LinkedHashSet<>();
                Set<Map<String, Object>> allChildNodes = new LinkedHashSet<>();
                Set<Map<String, Object>> allSiblingNodes = new LinkedHashSet<>();

                return session.readTransaction(tx -> {
                    for (Map<String, Object> matchedNode : directSemanticResults) {
                        String entityId = (String) matchedNode.get("entityId");
                        String graphSource = (String) matchedNode.get("graphSource");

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

                    Map<String, Object> finalResult = new HashMap<>();
                    finalResult.put("queryText", queryText);
                    finalResult.put("knowledgeBaseId", minerIds != null ? minerIds : "all");
                    finalResult.put("matchedNodes", directSemanticResults);
                    finalResult.put("parentNodes", new ArrayList<>(allParentNodes));
                    finalResult.put("childNodes", new ArrayList<>(allChildNodes));
                    finalResult.put("siblingNodes", new ArrayList<>(allSiblingNodes));
                    finalResult.put("totalMatched", directSemanticResults.size());
                    finalResult.put("totalParents", allParentNodes.size());
                    finalResult.put("totalChildren", allChildNodes.size());
                    finalResult.put("totalSiblings", allSiblingNodes.size());
                    finalResult.put("semanticMatched", directSemanticResults.size());
                    finalResult.put("keywordSupplemented", 0);
                    finalResult.put("searchMethod", "semantic_text_with_relations");
                    finalResult.put("similarityThreshold", similarityThreshold);
                    finalResult.put("embeddingDimension", embeddingDimension);

                    return finalResult;
                });
            }
            
            // 2. 动态创建图投影（只加载数值型属性，String属性后续通过查询获取）
            projectionName = "temp_semantic_search_" + System.currentTimeMillis();
            
            String createProjectionQuery = """
                CALL gds.graph.project(
                    $projectionName,
                    "*",
                    "*"
                )
                YIELD graphName, nodeCount, relationshipCount
                RETURN graphName, nodeCount, relationshipCount
                """;
                
            Map<String, Object> projectionParams = Map.of("projectionName", projectionName);
            Result projectionResult = session.run(createProjectionQuery, projectionParams);
            Record projectionRecord = projectionResult.single();
            
            int nodeCount = projectionRecord.get("nodeCount").asInt();
            int relationshipCount = projectionRecord.get("relationshipCount").asInt();
            
            log.info("图投影创建成功: {} 个节点, {} 个关系", nodeCount, relationshipCount);
            
            if (nodeCount == 0) {
                return Map.of(
                    "queryText", queryText,
                    "matchedNodes", Collections.emptyList(),
                    "parentNodes", Collections.emptyList(),
                    "childNodes", Collections.emptyList(),
                    "siblingNodes", Collections.emptyList(),
                    "totalMatched", 0,
                    "searchMethod", "no_data",
                    "message", "指定图谱中没有找到节点数据"
                );
            }
            
            // 3. 运行FastRP算法生成嵌入
            String fastRpQuery = """
                CALL gds.fastRP.mutate(
                    $projectionName,
                    {
                        embeddingDimension: $dimension,
                        iterationWeights: [1.0, 1.0, 1.0, 1.0],
                        mutateProperty: 'tempEmbedding',
                        randomSeed: 42
                    }
                )
                YIELD nodePropertiesWritten
                RETURN nodePropertiesWritten
                """;
                
            Map<String, Object> fastRpParams = Map.of(
                "projectionName", projectionName,
                "dimension", embeddingDimension
            );
            
            Result fastRpResult = session.run(fastRpQuery, fastRpParams);
            Record fastRpRecord = fastRpResult.single();
            int embeddedNodes = fastRpRecord.get("nodePropertiesWritten").asInt();
            
            log.info("FastRP嵌入生成完成: {} 个节点", embeddedNodes);
            
            // 4. 执行语义搜索（结合GDS嵌入和原始节点查询）
            String semanticSearchQuery = """
                CALL gds.graph.nodeProperty.stream(
                    $projectionName,
                    'tempEmbedding'
                )
                YIELD nodeId, propertyValue as embedding
                WITH gds.util.asNode(nodeId) as node, embedding
                WHERE embedding IS NOT NULL
                WITH node, embedding, 
                     gds.similarity.cosine(embedding, $queryEmbedding) as cosineSimilarity
                WHERE cosineSimilarity >= $threshold
                WITH node, cosineSimilarity,
                     node.entity_id as entityId,
                     node.entity_type as entityType,
                     node.description as description,
                     node.graph_source as graphSource
                WHERE graphSource IS NOT NULL
                """;
                
            // 添加minerId过滤条件
            StringBuilder queryBuilder = new StringBuilder(semanticSearchQuery);
            if (minerIds != null && !minerIds.isEmpty()) {
                queryBuilder.append("AND graphSource IN $minerIds ");
            }
            
            queryBuilder.append("""
                WITH node, cosineSimilarity, entityId, entityType, description, graphSource,
                CASE 
                    WHEN entityId CONTAINS $queryText THEN 0.3
                    WHEN description CONTAINS $queryText THEN 0.2
                    ELSE 0.0
                END as textSimilarity
                WITH node, cosineSimilarity + textSimilarity as totalSimilarity,
                     entityId, entityType, description, graphSource
                RETURN entityId, entityType, description, graphSource, totalSimilarity as similarity
                ORDER BY totalSimilarity DESC
                LIMIT $limit
                """);
            
            Map<String, Object> searchParams = new HashMap<>();
            searchParams.put("projectionName", projectionName);
            searchParams.put("queryEmbedding", queryEmbedding);
            searchParams.put("queryText", queryText);
            searchParams.put("threshold", similarityThreshold);
            searchParams.put("limit", limit);
            if (minerIds != null && !minerIds.isEmpty()) {
                searchParams.put("minerIds", minerIds);
            }
            
            Result searchResult = session.run(queryBuilder.toString(), searchParams);
            List<Map<String, Object>> semanticResults = searchResult.list(record -> {
                Map<String, Object> result = new HashMap<>(record.asMap());
                result.put("searchType", "semantic");
                return result;
            });
            
            // 5. 如果语义搜索结果不足，补充关键词搜索结果
            log.info("语义搜索找到 {} 个结果（阈值={}）", semanticResults.size(), similarityThreshold);
            
            // 添加调试信息：显示所有节点的相似度分数
            if (semanticResults.isEmpty()) {
                log.warn("语义搜索没有找到任何结果，可能的原因：");
                log.warn("1. 相似度阈值 {} 过高", similarityThreshold);
                log.warn("2. 图中只有 {} 个节点，数据太少", "检查节点数量");
                log.warn("3. 嵌入向量质量问题");
                
                // 查看所有节点的嵌入向量
                String debugQuery = """
                    CALL gds.graph.nodeProperty.stream($projectionName, 'tempEmbedding')
                    YIELD nodeId, propertyValue as embedding
                    WITH gds.util.asNode(nodeId) as node, embedding
                    WHERE embedding IS NOT NULL
                    WITH node, embedding,
                         gds.similarity.cosine(embedding, $queryEmbedding) as similarity
                    RETURN node.entity_id as entityId, node.description as description, similarity
                    ORDER BY similarity DESC
                    LIMIT 10
                    """;
                
                try {
                    Result debugResult = session.run(debugQuery, searchParams);
                    log.info("所有节点的相似度分数：");
                    debugResult.forEachRemaining(record -> {
                        log.info("节点：{}, 描述：{}, 相似度：{}", 
                            record.get("entityId").asString(""),
                            record.get("description").asString("").substring(0, Math.min(50, record.get("description").asString("").length())),
                            record.get("similarity").asDouble()
                        );
                    });
                } catch (Exception debugEx) {
                    log.warn("调试查询失败: {}", debugEx.getMessage());
                }
            }
            
            List<Map<String, Object>> matchedNodes = new ArrayList<>(semanticResults);
            
            if (semanticResults.size() < limit) {
                int remainingLimit = limit - semanticResults.size();
                Set<String> existingEntityIds = semanticResults.stream()
                    .map(r -> (String) r.get("entityId"))
                    .collect(Collectors.toSet());
                    
                List<Map<String, Object>> keywordResults = searchNodes(queryText, 
                    minerIds != null && !minerIds.isEmpty() ? minerIds.get(0) : null, 
                    remainingLimit * 2);
                    
                keywordResults.stream()
                    .filter(r -> !existingEntityIds.contains(r.get("entityId")))
                    .limit(remainingLimit)
                    .forEach(r -> {
                        r.put("similarity", 0.1);
                        r.put("searchType", "keyword_supplement");
                        matchedNodes.add(r);
                    });
            }
            
            // 6. 为每个匹配的节点获取父子兄弟节点
            Set<Map<String, Object>> allParentNodes = new LinkedHashSet<>();
            Set<Map<String, Object>> allChildNodes = new LinkedHashSet<>();
            Set<Map<String, Object>> allSiblingNodes = new LinkedHashSet<>();
            
            return session.readTransaction(tx -> {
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
                
                Map<String, Object> finalResult = new HashMap<>();
                finalResult.put("queryText", queryText);
                finalResult.put("knowledgeBaseId", minerIds != null ? minerIds : "all");
                finalResult.put("matchedNodes", matchedNodes);
                finalResult.put("parentNodes", new ArrayList<>(allParentNodes));
                finalResult.put("childNodes", new ArrayList<>(allChildNodes));
                finalResult.put("siblingNodes", new ArrayList<>(allSiblingNodes));
                finalResult.put("totalMatched", matchedNodes.size());
                finalResult.put("totalParents", allParentNodes.size());
                finalResult.put("totalChildren", allChildNodes.size());
                finalResult.put("totalSiblings", allSiblingNodes.size());
                finalResult.put("semanticMatched", semanticResults.size());
                finalResult.put("keywordSupplemented", matchedNodes.size() - semanticResults.size());
                finalResult.put("searchMethod", "one_step_semantic_with_relations");
                finalResult.put("similarityThreshold", similarityThreshold);
                finalResult.put("embeddingDimension", embeddingDimension);
                finalResult.put("projectionStats", Map.of(
                    "nodeCount", nodeCount,
                    "relationshipCount", relationshipCount,
                    "embeddedNodes", embeddedNodes
                ));
                
                log.info("一体化语义搜索(含关联)完成: 匹配={}, 父={}, 子={}, 兄弟={}", 
                        matchedNodes.size(), allParentNodes.size(), allChildNodes.size(), allSiblingNodes.size());
                
                return finalResult;
            });
            
        } catch (Exception e) {
            log.error("一体化语义搜索(含关联)失败: queryText={}, error={}", queryText, e.getMessage(), e);
            return searchNodesWithRelationsKeywordFallback(queryText, minerIds, parentCount, childCount, siblingCount, limit);
        } finally {
            // 7. 清理投影（无论成功失败都要清理，但要检查投影是否存在）
            if (projectionName != null) {
                try (Session cleanupSession = neo4jDriver.session()) {
                    // 先检查投影是否存在
                    String checkQuery = "CALL gds.graph.exists($projectionName) YIELD exists RETURN exists";
                    Result checkResult = cleanupSession.run(checkQuery, Map.of("projectionName", projectionName));
                    
                    if (checkResult.hasNext() && checkResult.next().get("exists").asBoolean()) {
                        cleanupSession.run("CALL gds.graph.drop($projectionName)", 
                                         Map.of("projectionName", projectionName));
                        log.info("图投影已清理: {}", projectionName);
                    } else {
                        log.info("图投影不存在，无需清理: {}", projectionName);
                    }
                } catch (Exception e) {
                    log.warn("清理图投影时发生错误: {}, error={}", projectionName, e.getMessage());
                }
            }
        }
    }

    /**
     * 关键词搜索回退方法（包含关联节点）
     */
    private Map<String, Object> searchNodesWithRelationsKeywordFallback(String queryText, List<String> minerIds, 
                                                                       int parentCount, int childCount, int siblingCount, int limit) {
        log.info("回退到关键词搜索(含关联): queryText={}", queryText);
        
        Map<String, Object> result = searchNodesWithRelations(queryText, minerIds, parentCount, childCount, siblingCount, limit);
        
        // 创建可变Map，避免UnsupportedOperationException
        Map<String, Object> mutableResult = new HashMap<>(result);
        mutableResult.put("searchMethod", "keyword_fallback_with_relations");
        mutableResult.put("note", "语义搜索不可用，使用关键词搜索");
        
        return mutableResult;
    }

    /**
     * 生成查询文本的嵌入向量 - 真正的语义向量化实现
     * 
     * @param queryText 查询文本
     * @param targetDimension 目标维度（与FastRP保持一致）
     * @return 嵌入向量
     */
    private List<Double> generateQueryEmbedding(String queryText, int targetDimension) {
        try {
            log.info("正在生成查询文本的语义向量: {}，目标维度: {}", queryText, targetDimension);
            
            // 构建请求体
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", embeddingModel);
            requestBody.put("input", queryText);
            
            // 设置请求头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(embeddingApiKey);
            
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);
            
            // 发送请求到向量化API
            ResponseEntity<Map> response = restTemplate.postForEntity(
                embeddingEndpoint, request, Map.class);
                
            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                Map<String, Object> responseBody = response.getBody();
                
                // 解析响应格式（兼容OpenAI格式）
                List<Map<String, Object>> data = (List<Map<String, Object>>) responseBody.get("data");
                if (data != null && !data.isEmpty()) {
                    List<Double> embedding = (List<Double>) data.get(0).get("embedding");
                    
                    if (embedding != null && !embedding.isEmpty()) {
                        // 调整向量维度
                        List<Double> adjustedEmbedding = adjustVectorDimension(embedding, targetDimension);
                        log.info("成功生成语义向量，原始维度: {}，调整后维度: {}", embedding.size(), adjustedEmbedding.size());
                        return adjustedEmbedding;
                    }
                }
            }
            
            log.warn("向量化API响应异常: {}", response.getBody());
            return generateFallbackEmbedding(queryText, targetDimension);
            
        } catch (Exception e) {
            log.error("向量化API调用失败: {}", e.getMessage(), e);
            return generateFallbackEmbedding(queryText, targetDimension);
        }
    }

    /**
     * 为文本节点生成一次性嵌入（按需懒生成），存储到 n.textEmbedding
     * 为了避免全库计算，支持上限数量限制。
     */
    private void ensureNodeTextEmbeddings(Session session, List<String> minerIds, int dimension, int maxNodes) {
        try {
            // 统计已有向量的节点数量
            StringBuilder countQuery = new StringBuilder();
            countQuery.append("MATCH (n) WHERE n.graph_source IS NOT NULL ");
            if (minerIds != null && !minerIds.isEmpty()) {
                countQuery.append("AND n.graph_source IN $minerIds ");
            }
            countQuery.append("AND n.textEmbedding IS NOT NULL RETURN count(n) as cnt");
            Map<String, Object> countParams = new HashMap<>();
            if (minerIds != null && !minerIds.isEmpty()) countParams.put("minerIds", minerIds);
            int existingCount = session.run(countQuery.toString(), countParams)
                .single().get("cnt").asInt(0);

            StringBuilder findQuery = new StringBuilder();
            findQuery.append("MATCH (n) WHERE n.graph_source IS NOT NULL ");
            if (minerIds != null && !minerIds.isEmpty()) {
                findQuery.append("AND n.graph_source IN $minerIds ");
            }
            findQuery.append("AND (n.textEmbedding IS NULL OR size(n.textEmbedding) = 0) ");
            findQuery.append("RETURN n.entity_id as entityId, n.description as description, n.graph_source as graphSource ");
            findQuery.append("LIMIT $maxNodes");

            Map<String, Object> params = new HashMap<>();
            params.put("maxNodes", maxNodes);
            if (minerIds != null && !minerIds.isEmpty()) {
                params.put("minerIds", minerIds);
            }

            Result toEmbed = session.run(findQuery.toString(), params);
            List<Record> records = toEmbed.list();
            if (records.isEmpty()) {
                log.info("节点懒向量化：已存在向量的节点数={}，无需新增", existingCount);
                return;
            }

            for (Record r : records) {
                String entityId = r.get("entityId").asString("");
                String description = r.get("description").asString("");
                String text = description != null && !description.isBlank() ? description : entityId;
                List<Double> emb = generateQueryEmbedding(text, dimension);
                if (emb == null || emb.isEmpty()) continue;

                session.run("""
                    MATCH (n {entity_id: $entityId, graph_source: $graphSource})
                    SET n.textEmbedding = $embedding
                    RETURN n.entity_id as entityId
                """, Map.of(
                    "entityId", entityId,
                    "graphSource", r.get("graphSource").asString(""),
                    "embedding", emb
                ));
            }
            log.info("节点懒向量化完成：已有={}，本次新增={} (最多处理={})", existingCount, records.size(), maxNodes);
        } catch (Exception e) {
            log.warn("ensureNodeTextEmbeddings 出错: {}", e.getMessage());
        }
    }
    
    /**
     * 调整向量维度
     */
    private List<Double> adjustVectorDimension(List<Double> originalVector, int targetDimension) {
        if (originalVector.size() == targetDimension) {
            return originalVector;
        }
        
        List<Double> adjustedVector = new ArrayList<>();
        
        if (originalVector.size() > targetDimension) {
            // 降维：取前N个维度的平均值或直接截取
            int segmentSize = originalVector.size() / targetDimension;
            for (int i = 0; i < targetDimension; i++) {
                double sum = 0.0;
                int start = i * segmentSize;
                int end = Math.min(start + segmentSize, originalVector.size());
                for (int j = start; j < end; j++) {
                    sum += originalVector.get(j);
                }
                adjustedVector.add(sum / (end - start));
            }
        } else {
            // 升维：重复或插值
            double ratio = (double) originalVector.size() / targetDimension;
            for (int i = 0; i < targetDimension; i++) {
                int sourceIndex = (int) Math.floor(i * ratio);
                sourceIndex = Math.min(sourceIndex, originalVector.size() - 1);
                adjustedVector.add(originalVector.get(sourceIndex));
            }
        }
        
        return adjustedVector;
    }
    
    /**
     * 生成备用的伪语义向量（基于文本特征）
     */
    private List<Double> generateFallbackEmbedding(String queryText, int dimension) {
        log.info("使用备用方案生成语义向量，维度: {}", dimension);
        
        // 基于文本特征生成伪语义向量
        List<Double> embedding = new ArrayList<>();
        Random random = new Random(queryText.hashCode()); // 使用文本hash作为种子，保证相同文本生成相同向量
        
        // 生成指定维度的向量
        for (int i = 0; i < dimension; i++) {
            // 基于文本内容和位置生成向量分量
            double value = 0.0;
            
            // 字符特征
            if (i < queryText.length()) {
                char ch = queryText.charAt(i % queryText.length());
                value += (double) ch / 1000.0;
            }
            
            // 长度特征
            value += Math.sin(queryText.length() * i * 0.1) * 0.1;
            
            // 添加随机噪声但保持一致性
            value += (random.nextGaussian() * 0.05);
            
            // 归一化到[-1, 1]
            value = Math.tanh(value);
            
            embedding.add(value);
        }
        
        log.info("生成备用语义向量，维度: {}", embedding.size());
        return embedding;
    }

    /**
     * 回退到关键词搜索
     */
    private Map<String, Object> fallbackToKeywordSearch(String queryText, List<String> minerIds, int limit) {
        log.info("回退到关键词搜索: queryText={}", queryText);
        
        List<Map<String, Object>> keywordResults = searchNodes(queryText, 
            minerIds != null && !minerIds.isEmpty() ? minerIds.get(0) : null, 
            limit);
            
        keywordResults.forEach(r -> {
            r.put("searchType", "keyword_fallback");
            double relevanceScore = ((Number) r.getOrDefault("relevanceScore", 0)).doubleValue();
            r.put("similarity", relevanceScore / 2.0); // 转换相关性分数为相似度
        });
        
        Map<String, Object> result = new HashMap<>();
        result.put("queryText", queryText);
        result.put("knowledgeBaseId", minerIds != null ? minerIds : "all");
        result.put("results", keywordResults);
        result.put("totalMatched", keywordResults.size());
        result.put("semanticMatched", 0);
        result.put("keywordSupplemented", keywordResults.size());
        result.put("searchMethod", "keyword_fallback");
        result.put("note", "语义搜索不可用，使用关键词搜索");
        
        return result;
    }
}