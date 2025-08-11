package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.entity.integrity.CsKnowledgeFile;
import com.llm.nlp.mapper.integrity.CsKnowledgeFileMapper;
import com.llm.nlp.service.integrity.KnowledgeFileService;
import com.llm.nlp.service.integrity.MinioService;
import com.llm.nlp.dto.integrity.KnowledgeFileDto;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.beans.BeanUtils;

import java.time.LocalDateTime;

@Service
public class KnowledgeFileServiceImpl implements KnowledgeFileService {

    @Resource
    private MinioService minioService;
    @Resource
    private CsKnowledgeFileMapper knowledgeFileMapper;
    @Resource
    private com.llm.nlp.config.MinerUProperties minerUProperties;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public com.llm.nlp.dto.integrity.KnowledgeFileDto uploadKnowledgeFile(Long knowledgeBaseId, MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }
        // 校验文件格式：仅支持 PDF、PNG、JPG、JPEG
        String originalName = file.getOriginalFilename();
        if (originalName == null || !originalName.contains(".")) {
            throw new IllegalArgumentException("文件格式不受支持");
        }
        // 1. 上传源文件到 MinIO（knowledge_file/source_file 前缀）
        String objectUrl = minioService.uploadKnowledgeFile(file);

        // 2. 调用第三方接口进行文件解析
        // 使用 Apache HttpClient 设置更长超时，避免大文件解析超时
        org.apache.hc.core5.util.Timeout timeout10s = org.apache.hc.core5.util.Timeout.ofSeconds(10);
        org.apache.hc.core5.util.Timeout timeout10min = org.apache.hc.core5.util.Timeout.ofMinutes(10);
        org.apache.hc.client5.http.config.RequestConfig config = org.apache.hc.client5.http.config.RequestConfig.custom()
                .setConnectTimeout(timeout10s)              // 10 秒建立连接
                .setConnectionRequestTimeout(timeout10s)    // 连接池超时
                .setResponseTimeout(timeout10min)            // 10 分钟读取超时
                .build();
        org.apache.hc.client5.http.impl.classic.CloseableHttpClient httpClient = org.apache.hc.client5.http.impl.classic.HttpClients.custom()
                .setDefaultRequestConfig(config)
                .build();
        org.springframework.http.client.HttpComponentsClientHttpRequestFactory requestFactory = new org.springframework.http.client.HttpComponentsClientHttpRequestFactory(httpClient);
        org.springframework.web.client.RestTemplate restTemplate = new org.springframework.web.client.RestTemplate(requestFactory);
        org.springframework.util.LinkedMultiValueMap<String, Object> body = new org.springframework.util.LinkedMultiValueMap<>();
        body.add("file", new org.springframework.core.io.ByteArrayResource(file.getBytes()) {
            @Override
            public String getFilename() {
                return file.getOriginalFilename();
            }
        });
        body.add("lang", "ch");
        body.add("method", "auto");
        body.add("backend", "pipeline");
        body.add("formula", "true");
        body.add("table", "true");

        org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
        headers.setContentType(org.springframework.http.MediaType.MULTIPART_FORM_DATA);
        org.springframework.http.HttpEntity<org.springframework.util.MultiValueMap<String, Object>> requestEntity = new org.springframework.http.HttpEntity<>(body, headers);

        String uploadApi = minerUProperties.getBaseUrl() + minerUProperties.getUploadPath();
        com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        java.util.Map<String, Object> uploadResp = restTemplate.postForObject(uploadApi, requestEntity, java.util.Map.class);
        if (uploadResp == null || Boolean.FALSE.equals(uploadResp.get("success"))) {
            throw new RuntimeException("文件解析失败");
        }
        String minerId = (String) uploadResp.get("output_id");

        // 3. 依次调用 5 个接口获取 JSON 结果
        String prefixUrl = minerUProperties.getBaseUrl() + "/";
        java.util.Map<String, String> apiMap = new java.util.LinkedHashMap<>();
        apiMap.put("pdf_layout_path", "get_layout_pdf/" + minerId);
        apiMap.put("content_block_path", "get_middle_json/" + minerId);
        apiMap.put("enhance_layout_path", "get_enhanced_layout/" + minerId);
        apiMap.put("content_list_path", "get_content_list/" + minerId);
        apiMap.put("markdown_path", "view_markdown/" + minerId);

        java.util.Map<String, String> pathMap = new java.util.HashMap<>();
        for (java.util.Map.Entry<String, String> entry : apiMap.entrySet()) {
            String key = entry.getKey();
            String apiPath = prefixUrl + entry.getValue();

            // 直接获取字符串结果，方便后续判断
            String respStr = restTemplate.getForObject(apiPath, String.class);
            if (respStr == null) {
                throw new RuntimeException("调用接口" + apiPath + " 失败");
            }

            byte[] data;
            String contentType;
            String ext;

            com.fasterxml.jackson.databind.JsonNode rootNode = mapper.readTree(respStr);
            if ("markdown_path".equals(key)) {
                // markdown 专用
                String mdContent;
                if (rootNode.has("markdown")) {
                    mdContent = rootNode.get("markdown").asText();
                } else if (rootNode.has("md_data")) {
                    mdContent = rootNode.get("md_data").asText();
                } else {
                    mdContent = respStr;
                }
                data = mdContent.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                contentType = "text/markdown";
                ext = ".md";
            } else {
                // 其余统一按 JSON 保存
                data = respStr.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                contentType = "application/json";
                ext = ".json";
            }

            // 路径 knowledge_file/miner_file/<minerId>/<key>.<ext>
            String objectName = String.format("knowledge_file/miner_file/%s/%s%s", minerId, key, ext);
            String url = minioService.uploadBytes(data, objectName, contentType);
            pathMap.put(key, url);
        }

        // 4. 组装实体并入库
        CsKnowledgeFile record = new CsKnowledgeFile();
        record.setKnowledgeBaseId(knowledgeBaseId);
        record.setFileName(file.getOriginalFilename());
        record.setFilePath(objectUrl);
        record.setCreateTime(LocalDateTime.now());
        double sizeKb = file.getSize() / 1024.0;
        java.math.BigDecimal bd = new java.math.BigDecimal(sizeKb).setScale(2, java.math.RoundingMode.HALF_UP);
        record.setFileSize(bd.doubleValue());
        record.setMinerId(minerId);
        record.setPdfLayoutPath(pathMap.get("pdf_layout_path"));
        record.setContentBlockPath(pathMap.get("content_block_path"));
        record.setEnhanceLayoutPath(pathMap.get("enhance_layout_path"));
        record.setContentListPath(pathMap.get("content_list_path"));
        record.setMarkdownPath(pathMap.get("markdown_path"));
        // graphmlPath 预留为空

        knowledgeFileMapper.insert(record);
        // 转换为 DTO 返回
        com.llm.nlp.dto.integrity.KnowledgeFileDto dto = new com.llm.nlp.dto.integrity.KnowledgeFileDto();
        org.springframework.beans.BeanUtils.copyProperties(record, dto);
        return dto;
    }

    @Override
    public boolean deleteKnowledgeFile(Long id) throws Exception {
        CsKnowledgeFile file = knowledgeFileMapper.selectById(id);
        if (file == null) {
            return false;
        }
        // 调用 MinerU 删除远端文件
        if (file.getMinerId() != null && !file.getMinerId().isBlank()) {
            String deleteApi = minerUProperties.getBaseUrl() + minerUProperties.getDeletePathPrefix() + file.getMinerId();
            try {
                new org.springframework.web.client.RestTemplate().delete(deleteApi);
            } catch (Exception ignore) {
                // 远端文件删除失败不影响本地清理
            }
        }

        // 删除 MinIO 上对象
        java.util.List<String> urls = java.util.Arrays.asList(
                file.getFilePath(),
                file.getPdfLayoutPath(),
                file.getContentBlockPath(),
                file.getEnhanceLayoutPath(),
                file.getContentListPath(),
                file.getMarkdownPath(),
                file.getGraphmlPath()
        );
        for (String url : urls) {
            if (url != null && !url.isBlank()) {
                try {
                    minioService.deleteObjectByUrl(url);
                } catch (Exception ignore) {
                    // 记录日志，继续删除其他文件
                }
            }
        }
        knowledgeFileMapper.deleteById(id);
        return true;
    }

    @Override
    public java.util.List<KnowledgeFileDto> getFiles(Long knowledgeBaseId) {
        java.util.List<CsKnowledgeFile> list = knowledgeFileMapper.selectByKnowledgeBaseId(knowledgeBaseId);
        java.util.List<KnowledgeFileDto> result = new java.util.ArrayList<>();
        for (CsKnowledgeFile item : list) {
            KnowledgeFileDto dto = new KnowledgeFileDto();
            BeanUtils.copyProperties(item, dto);
            result.add(dto);
        }
        return result;
    }

    @Override
    @org.springframework.transaction.annotation.Transactional(rollbackFor = Exception.class)
    public String updateGraphmlPath(Long id, String graphmlPath) {
        if (id == null) {
            return "文件ID不能为空";
        }
        if (graphmlPath == null || graphmlPath.isBlank()) {
            return "graphmlPath不能为空";
        }
        CsKnowledgeFile file = knowledgeFileMapper.selectById(id);
        if (file == null) {
            return "记录不存在";
        }
        knowledgeFileMapper.updateGraphmlPath(id, graphmlPath);
        return null;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public KnowledgeFileDto uploadManualKnowledgeFile(Long knowledgeBaseId,
                                                      MultipartFile sourceFile,
                                                      MultipartFile contentListFile,
                                                      MultipartFile markdownFile) throws Exception {
        if (knowledgeBaseId == null) {
            throw new IllegalArgumentException("knowledgeBaseId 不能为空");
        }
        if (sourceFile == null || sourceFile.isEmpty()) {
            throw new IllegalArgumentException("原文件不能为空");
        }

        // 1) 上传原文件到 knowledge_file/source_file 目录（沿用现有方法）
        String sourceUrl = minioService.uploadKnowledgeFile(sourceFile);

        // 2) 生成 uuid 作为 miner_id
        String minerId = java.util.UUID.randomUUID().toString();

        // 3) 将 content_list 和 markdown 文件上传到 knowledge_file/miner_file/<uuid>/
        String contentListUrl = null;
        String markdownUrl = null;
        if (contentListFile != null && !contentListFile.isEmpty()) {
            String dir = "knowledge_file/miner_file/" + minerId;
            contentListUrl = minioService.uploadFile(contentListFile, dir);
        }
        if (markdownFile != null && !markdownFile.isEmpty()) {
            String dir = "knowledge_file/miner_file/" + minerId;
            markdownUrl = minioService.uploadFile(markdownFile, dir);
        }

        // 4) 计算文件大小（KB，保留两位小数）
        double sizeKb = sourceFile.getSize() / 1024.0;
        java.math.BigDecimal bd = new java.math.BigDecimal(sizeKb).setScale(2, java.math.RoundingMode.HALF_UP);

        // 5) 入库，仅设置指定字段，其它置为 null
        CsKnowledgeFile record = new CsKnowledgeFile();
        record.setKnowledgeBaseId(knowledgeBaseId);
        record.setFileName(sourceFile.getOriginalFilename());
        record.setFilePath(sourceUrl);
        record.setFileSize(bd.doubleValue());
        record.setCreateTime(java.time.LocalDateTime.now());
        record.setMinerId(minerId);
        record.setContentListPath(contentListUrl);
        record.setMarkdownPath(markdownUrl);
        // 其他字段保持为 null

        knowledgeFileMapper.insert(record);

        KnowledgeFileDto dto = new KnowledgeFileDto();
        org.springframework.beans.BeanUtils.copyProperties(record, dto);
        return dto;
    }
} 