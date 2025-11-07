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
     * 预计算并持久化指定图谱(minerId)下所有节点的文本嵌入向量，写入 n.textEmbedding。
     * 仅为缺失向量的节点生成，已存在的不会重复计算。
     */
    public Map<String, Object> precomputeTextEmbeddingsForMiner(String minerId) {
        Objects.requireNonNull(minerId, "minerId must not be null");
        int processed = 0;
        int alreadyEmbedded = 0;
        int toProcessBefore = 0;
        int batchSize = 500;
        int dimension = defaultEmbeddingDimension;

        try (Session session = neo4jDriver.session()) {
            // 统计已嵌入与待处理数量
            Result existCnt = session.run(
                "MATCH (n) WHERE n.graph_source = $minerId AND n.textEmbedding IS NOT NULL RETURN count(n) as cnt",
                Map.of("minerId", minerId)
            );
            alreadyEmbedded = existCnt.single().get("cnt").asInt(0);

            Result todoCnt = session.run(
                "MATCH (n) WHERE n.graph_source = $minerId AND (n.textEmbedding IS NULL OR size(n.textEmbedding) = 0) RETURN count(n) as cnt",
                Map.of("minerId", minerId)
            );
            toProcessBefore = todoCnt.single().get("cnt").asInt(0);

            if (toProcessBefore == 0) {
                log.info("矿工ID={} 的节点已全部具备向量，无需预计算", minerId);
                return Map.of(
                    "success", true,
                    "minerId", minerId,
                    "alreadyEmbedded", alreadyEmbedded,
                    "newlyEmbedded", 0,
                    "totalMissingBefore", 0
                );
            }

            while (true) {
                Result toEmbed = session.run(
                    "MATCH (n) WHERE n.graph_source = $minerId AND (n.textEmbedding IS NULL OR size(n.textEmbedding) = 0) " +
                    "RETURN n.entity_id as entityId, n.description as description, n.graph_source as graphSource LIMIT $batch",
                    Map.of("minerId", minerId, "batch", batchSize)
                );
                List<Record> records = toEmbed.list();
                if (records.isEmpty()) break;

                for (Record r : records) {
                    String entityId = r.get("entityId").asString("");
                    String description = r.get("description").asString("");
                    String text = (description != null && !description.isBlank()) ? description : entityId;
                    List<Double> embedding = generateQueryEmbedding(text, dimension);
                    if (embedding == null || embedding.isEmpty()) continue;

                    session.run(
                        "MATCH (n {entity_id: $entityId, graph_source: $graphSource}) SET n.textEmbedding = $embedding RETURN n.entity_id as entityId",
                        Map.of(
                            "entityId", entityId,
                            "graphSource", r.get("graphSource").asString(""),
                            "embedding", embedding
                        )
                    );
                    processed++;
                }

                // 若本次不足一批，说明已处理完
                if (records.size() < batchSize) break;
            }

            log.info("预计算完成: minerId={}, 新增嵌入={}, 之前已存在嵌入={}", minerId, processed, alreadyEmbedded);
            return Map.of(
                "success", true,
                "minerId", minerId,
                "alreadyEmbedded", alreadyEmbedded,
                "newlyEmbedded", processed,
                "totalMissingBefore", toProcessBefore
            );
        } catch (Exception e) {
            log.error("预计算文本向量失败: minerId={}, error={}", minerId, e.getMessage(), e);
            return Map.of(
                "success", false,
                "minerId", minerId,
                "error", e.getMessage()
            );
        }
    }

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
                
                // 2. 按相似度优先收集所有类型的关联节点
                Set<Map<String, Object>> allParentNodes = new LinkedHashSet<>();
                Set<Map<String, Object>> allChildNodes = new LinkedHashSet<>();
                Set<Map<String, Object>> allSiblingNodes = new LinkedHashSet<>();
                
                // 用于去重
                Set<String> collectedParentKeys = new HashSet<>();
                Set<String> collectedChildKeys = new HashSet<>();
                Set<String> collectedSiblingKeys = new HashSet<>();
                
                for (Map<String, Object> matchedNode : matchedNodes) {
                    String entityId = (String) matchedNode.get("entityId");
                    String graphSource = (String) matchedNode.get("graphSource");
                    
                    // 优化：按matchedNodes的相似度顺序收集父节点，达到parentCount限制后停止
                    if (parentCount > 0 && allParentNodes.size() < parentCount) {
                        int remainingParentCount = parentCount - allParentNodes.size();
                        String parentQuery = """
                            MATCH (parent)-[r]->(current {entity_id: $entityId, graph_source: $graphSource})
                            WHERE parent.graph_source = $graphSource
                            RETURN DISTINCT parent.entity_id as entityId, parent.entity_type as entityType,
                                   parent.description as description, parent.graph_source as graphSource,
                                   type(r) as relationshipType
                            LIMIT $remainingParentCount
                            """;
                        Result parentResult = tx.run(parentQuery, Map.of(
                            "entityId", entityId,
                            "graphSource", graphSource,
                            "remainingParentCount", remainingParentCount
                        ));
                        
                        List<Record> parentRecords = parentResult.list();
                        log.debug("节点 [{}] 查询到 {} 个父节点，当前已收集 {} 个父节点", 
                                entityId, parentRecords.size(), allParentNodes.size());
                        
                        parentRecords.forEach(record -> {
                            Map<String, Object> parentNode = record.asMap();
                            String parentKey = parentNode.get("entityId") + "_" + parentNode.get("graphSource");
                            if (!collectedParentKeys.contains(parentKey) && allParentNodes.size() < parentCount) {
                                collectedParentKeys.add(parentKey);
                                allParentNodes.add(parentNode);
                                log.debug("✓ 添加父节点: {} (来自匹配节点: {})", parentNode.get("entityId"), entityId);
                            }
                        });
                    }
                    
                    // 优化：按matchedNodes的相似度顺序收集子节点，达到childCount限制后停止
                    if (childCount > 0 && allChildNodes.size() < childCount) {
                        int remainingChildCount = childCount - allChildNodes.size();
                        
                        // 第一步：先尝试查询直接子节点（出边）
                        String childQuery = """
                            MATCH (current {entity_id: $entityId, graph_source: $graphSource})-[r]->(child)
                            WHERE child.graph_source = $graphSource
                            RETURN DISTINCT child.entity_id as entityId, child.entity_type as entityType,
                                   child.description as description, child.graph_source as graphSource,
                                   type(r) as relationshipType
                            LIMIT $remainingChildCount
                            """;
                        Result childResult = tx.run(childQuery, Map.of(
                            "entityId", entityId,
                            "graphSource", graphSource,
                            "remainingChildCount", remainingChildCount
                        ));
                        
                        List<Record> childRecords = childResult.list();
                        log.debug("节点 [{}] 查询到 {} 个直接子节点，当前已收集 {} 个子节点", 
                                entityId, childRecords.size(), allChildNodes.size());
                        
                        // 第二步：如果没有子节点，尝试查询所有关联节点（双向，包括兄弟节点）
                        if (childRecords.isEmpty()) {
                            log.debug("节点 [{}] 没有直接子节点，尝试查询关联节点（双向）", entityId);
                            String relatedQuery = """
                                MATCH (current {entity_id: $entityId, graph_source: $graphSource})-[r]-(related)
                                WHERE related.graph_source = $graphSource
                                  AND related.entity_id <> $entityId
                                RETURN DISTINCT related.entity_id as entityId, related.entity_type as entityType,
                                       related.description as description, related.graph_source as graphSource,
                                       type(r) as relationshipType
                                LIMIT $remainingChildCount
                                """;
                            Result relatedResult = tx.run(relatedQuery, Map.of(
                                "entityId", entityId,
                                "graphSource", graphSource,
                                "remainingChildCount", remainingChildCount
                            ));
                            childRecords = relatedResult.list();
                            log.debug("节点 [{}] 查询到 {} 个关联节点（作为补充）", entityId, childRecords.size());
                        }
                        
                        childRecords.forEach(record -> {
                            Map<String, Object> childNode = record.asMap();
                            String childKey = childNode.get("entityId") + "_" + childNode.get("graphSource");
                            if (!collectedChildKeys.contains(childKey) && allChildNodes.size() < childCount) {
                                collectedChildKeys.add(childKey);
                                allChildNodes.add(childNode);
                                log.debug("✓ 添加子节点: {} (来自匹配节点: {})", childNode.get("entityId"), entityId);
                            }
                        });
                    }
                    
                    // 优化：按matchedNodes的相似度顺序收集兄弟节点，达到siblingCount限制后停止
                    if (siblingCount > 0 && allSiblingNodes.size() < siblingCount) {
                        int remainingSiblingCount = siblingCount - allSiblingNodes.size();
                        String siblingQuery = """
                            MATCH (parent)-[]->(current {entity_id: $entityId, graph_source: $graphSource})
                            MATCH (parent)-[r]->(sibling)
                            WHERE parent.graph_source = $graphSource 
                              AND sibling.graph_source = $graphSource
                              AND sibling.entity_id <> $entityId
                            RETURN DISTINCT sibling.entity_id as entityId, sibling.entity_type as entityType,
                                   sibling.description as description, sibling.graph_source as graphSource,
                                   type(r) as relationshipType
                            LIMIT $remainingSiblingCount
                            """;
                        Result siblingResult = tx.run(siblingQuery, Map.of(
                            "entityId", entityId,
                            "graphSource", graphSource,
                            "remainingSiblingCount", remainingSiblingCount
                        ));
                        
                        List<Record> siblingRecords = siblingResult.list();
                        log.debug("节点 [{}] 查询到 {} 个兄弟节点，当前已收集 {} 个兄弟节点", 
                                entityId, siblingRecords.size(), allSiblingNodes.size());
                        
                        siblingRecords.forEach(record -> {
                            Map<String, Object> siblingNode = record.asMap();
                            String siblingKey = siblingNode.get("entityId") + "_" + siblingNode.get("graphSource");
                            if (!collectedSiblingKeys.contains(siblingKey) && allSiblingNodes.size() < siblingCount) {
                                collectedSiblingKeys.add(siblingKey);
                                allSiblingNodes.add(siblingNode);
                                log.debug("✓ 添加兄弟节点: {} (来自匹配节点: {})", siblingNode.get("entityId"), entityId);
                            }
                        });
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
        try (Session session = neo4jDriver.session()) {
            // 始终使用与节点预计算一致的维度
            int effectiveDimension = defaultEmbeddingDimension;
            log.info("一体化语义搜索(预计算向量): queryText={}, minerIds={}, limit={}, threshold={}, dimension={}, parent={}, child={}, sibling={}", 
                    queryText, minerIds, limit, similarityThreshold, effectiveDimension, parentCount, childCount, siblingCount);

            // 仅生成查询向量，不再生成节点向量
            List<Double> queryEmbedding = generateQueryEmbedding(queryText, effectiveDimension);
            if (queryEmbedding == null || queryEmbedding.isEmpty()) {
                log.warn("无法生成查询向量，回退到关键词搜索");
                return searchNodesWithRelationsKeywordFallback(queryText, minerIds, parentCount, childCount, siblingCount, limit);
            }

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
            List<Map<String, Object>> semanticResults = directResult.list(record -> {
                Map<String, Object> map = new HashMap<>(record.asMap());
                map.put("searchType", "semantic_text");
                return map;
            });

            // 不再在检索时生成任何节点向量，若无结果直接回退到关键词
            if (semanticResults.isEmpty()) {
                return searchNodesWithRelationsKeywordFallback(queryText, minerIds, parentCount, childCount, siblingCount, limit);
            }

            // 若语义结果不足，补充关键词结果（避免重复）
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

            // 按相似度优先收集所有类型的关联节点
            Set<Map<String, Object>> allParentNodes = new LinkedHashSet<>();
            Set<Map<String, Object>> allChildNodes = new LinkedHashSet<>();
            Set<Map<String, Object>> allSiblingNodes = new LinkedHashSet<>();

            return session.readTransaction(tx -> {
                // 用于去重
                Set<String> collectedParentKeys = new HashSet<>();
                Set<String> collectedChildKeys = new HashSet<>();
                Set<String> collectedSiblingKeys = new HashSet<>();
                
                for (Map<String, Object> matchedNode : matchedNodes) {
                    String entityId = (String) matchedNode.get("entityId");
                    String graphSource = (String) matchedNode.get("graphSource");

                    // 优化：按matchedNodes的相似度顺序收集父节点，达到parentCount限制后停止
                    if (parentCount > 0 && allParentNodes.size() < parentCount) {
                        int remainingParentCount = parentCount - allParentNodes.size();
                        String parentQuery = """
                            MATCH (parent)-[r]->(current {entity_id: $entityId, graph_source: $graphSource})
                            WHERE parent.graph_source = $graphSource
                            RETURN DISTINCT parent.entity_id as entityId, parent.entity_type as entityType,
                                   parent.description as description, parent.graph_source as graphSource,
                                   type(r) as relationshipType
                            LIMIT $remainingParentCount
                            """;
                        Result parentResult = tx.run(parentQuery, Map.of(
                            "entityId", entityId,
                            "graphSource", graphSource,
                            "remainingParentCount", remainingParentCount
                        ));
                        
                        List<Record> parentRecords = parentResult.list();
                        log.debug("节点 [{}] 查询到 {} 个父节点，当前已收集 {} 个父节点", 
                                entityId, parentRecords.size(), allParentNodes.size());
                        
                        parentRecords.forEach(record -> {
                            Map<String, Object> parentNode = record.asMap();
                            String parentKey = parentNode.get("entityId") + "_" + parentNode.get("graphSource");
                            if (!collectedParentKeys.contains(parentKey) && allParentNodes.size() < parentCount) {
                                collectedParentKeys.add(parentKey);
                                allParentNodes.add(parentNode);
                                log.debug("✓ 添加父节点: {} (来自匹配节点: {})", parentNode.get("entityId"), entityId);
                            }
                        });
                    }

                    // 优化：按matchedNodes的相似度顺序收集子节点，达到childCount限制后停止
                    if (childCount > 0 && allChildNodes.size() < childCount) {
                        int remainingChildCount = childCount - allChildNodes.size();
                        
                        // 第一步：先尝试查询直接子节点（出边）
                        String childQuery = """
                            MATCH (current {entity_id: $entityId, graph_source: $graphSource})-[r]->(child)
                            WHERE child.graph_source = $graphSource
                            RETURN DISTINCT child.entity_id as entityId, child.entity_type as entityType,
                                   child.description as description, child.graph_source as graphSource,
                                   type(r) as relationshipType
                            LIMIT $remainingChildCount
                            """;
                        Result childResult = tx.run(childQuery, Map.of(
                            "entityId", entityId,
                            "graphSource", graphSource,
                            "remainingChildCount", remainingChildCount
                        ));
                        
                        List<Record> childRecords = childResult.list();
                        log.debug("节点 [{}] 查询到 {} 个直接子节点，当前已收集 {} 个子节点", 
                                entityId, childRecords.size(), allChildNodes.size());
                        
                        // 第二步：如果没有子节点，尝试查询所有关联节点（双向，包括兄弟节点）
                        if (childRecords.isEmpty()) {
                            log.debug("节点 [{}] 没有直接子节点，尝试查询关联节点（双向）", entityId);
                            String relatedQuery = """
                                MATCH (current {entity_id: $entityId, graph_source: $graphSource})-[r]-(related)
                                WHERE related.graph_source = $graphSource
                                  AND related.entity_id <> $entityId
                                RETURN DISTINCT related.entity_id as entityId, related.entity_type as entityType,
                                       related.description as description, related.graph_source as graphSource,
                                       type(r) as relationshipType
                                LIMIT $remainingChildCount
                                """;
                            Result relatedResult = tx.run(relatedQuery, Map.of(
                                "entityId", entityId,
                                "graphSource", graphSource,
                                "remainingChildCount", remainingChildCount
                            ));
                            childRecords = relatedResult.list();
                            log.debug("节点 [{}] 查询到 {} 个关联节点（作为补充）", entityId, childRecords.size());
                        }
                        
                        childRecords.forEach(record -> {
                            Map<String, Object> childNode = record.asMap();
                            String childKey = childNode.get("entityId") + "_" + childNode.get("graphSource");
                            if (!collectedChildKeys.contains(childKey) && allChildNodes.size() < childCount) {
                                collectedChildKeys.add(childKey);
                                allChildNodes.add(childNode);
                                log.debug("✓ 添加子节点: {} (来自匹配节点: {})", childNode.get("entityId"), entityId);
                            }
                        });
                    }

                    // 优化：按matchedNodes的相似度顺序收集兄弟节点，达到siblingCount限制后停止
                    if (siblingCount > 0 && allSiblingNodes.size() < siblingCount) {
                        int remainingSiblingCount = siblingCount - allSiblingNodes.size();
                        String siblingQuery = """
                            MATCH (parent)-[]->(current {entity_id: $entityId, graph_source: $graphSource})
                            MATCH (parent)-[r]->(sibling)
                            WHERE parent.graph_source = $graphSource 
                              AND sibling.graph_source = $graphSource
                              AND sibling.entity_id <> $entityId
                            RETURN DISTINCT sibling.entity_id as entityId, sibling.entity_type as entityType,
                                   sibling.description as description, sibling.graph_source as graphSource,
                                   type(r) as relationshipType
                            LIMIT $remainingSiblingCount
                            """;
                        Result siblingResult = tx.run(siblingQuery, Map.of(
                            "entityId", entityId,
                            "graphSource", graphSource,
                            "remainingSiblingCount", remainingSiblingCount
                        ));
                        
                        List<Record> siblingRecords = siblingResult.list();
                        log.debug("节点 [{}] 查询到 {} 个兄弟节点，当前已收集 {} 个兄弟节点", 
                                entityId, siblingRecords.size(), allSiblingNodes.size());
                        
                        siblingRecords.forEach(record -> {
                            Map<String, Object> siblingNode = record.asMap();
                            String siblingKey = siblingNode.get("entityId") + "_" + siblingNode.get("graphSource");
                            if (!collectedSiblingKeys.contains(siblingKey) && allSiblingNodes.size() < siblingCount) {
                                collectedSiblingKeys.add(siblingKey);
                                allSiblingNodes.add(siblingNode);
                                log.debug("✓ 添加兄弟节点: {} (来自匹配节点: {})", siblingNode.get("entityId"), entityId);
                            }
                        });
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
                finalResult.put("searchMethod", "precomputed_semantic_with_relations");
                finalResult.put("similarityThreshold", similarityThreshold);
                finalResult.put("embeddingDimension", effectiveDimension);
                return finalResult;
            });

        } catch (Exception e) {
            log.error("一体化语义搜索(预计算)失败: queryText={}, error={}", queryText, e.getMessage(), e);
            return searchNodesWithRelationsKeywordFallback(queryText, minerIds, parentCount, childCount, siblingCount, limit);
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