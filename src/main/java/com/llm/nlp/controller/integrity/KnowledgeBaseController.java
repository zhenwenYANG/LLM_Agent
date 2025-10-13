package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.integrity.KnowledgeBaseDto;
import com.llm.nlp.dto.integrity.KnowledgeFileDto;
import com.llm.nlp.service.integrity.KnowledgeBaseService;
import com.llm.nlp.service.integrity.KnowledgeFileService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/integrity/knowledge-base")
public class KnowledgeBaseController {

    private final KnowledgeBaseService knowledgeBaseService;
    private final KnowledgeFileService knowledgeFileService;

    @jakarta.annotation.Resource
    private com.llm.nlp.util.JwtUtil jwtUtil;

    @jakarta.annotation.Resource
    private com.llm.nlp.config.LightragProperties lightragProperties;

    @jakarta.annotation.Resource
    private com.llm.nlp.mapper.integrity.CsKnowledgeFileMapper knowledgeFileMapper;

    @jakarta.annotation.Resource
    private com.llm.nlp.service.integrity.UserService userService;

    public KnowledgeBaseController(KnowledgeBaseService knowledgeBaseService, KnowledgeFileService knowledgeFileService) {
        this.knowledgeBaseService = knowledgeBaseService;
        this.knowledgeFileService = knowledgeFileService;
    }

    /**
     * 查询知识库列表（可根据名称模糊搜索）
     */
    @GetMapping("/list")
    public ApiResult<List<KnowledgeBaseDto>> getKnowledgeBases(jakarta.servlet.http.HttpServletRequest request,
                                                               @RequestParam(value = "name", required = false) String name) {
        try {
            // 解析当前登录用户ID和管理员状态
            String token = request.getHeader("Authorization");
            Long userId = 0L;
            if (token != null && token.startsWith("Bearer ")) {
                token = token.substring(7);
                io.jsonwebtoken.Claims claims = jwtUtil.getClaimsFromToken(token);
                userId = Long.parseLong(claims.get("userId").toString());
            }
            return ApiResult.success(knowledgeBaseService.getKnowledgeBases(name, userId));
        } catch (Exception e) {
            return ApiResult.error("获取知识库列表失败：" + e.getMessage());
        }
    }

    /**
     * 新增知识库
     */
    @PostMapping
    public ApiResult<Boolean> addKnowledgeBase(jakarta.servlet.http.HttpServletRequest request,
                                               @RequestBody KnowledgeBaseDto dto) {
        try {
            // 如果前端未传 userId，尝试从 token 获取
            if (dto.getUserId() == null) {
                String token = request.getHeader("Authorization");
                if (token != null && token.startsWith("Bearer ")) {
                    token = token.substring(7);
                    io.jsonwebtoken.Claims claims = jwtUtil.getClaimsFromToken(token);
                    dto.setUserId(Long.parseLong(claims.get("userId").toString()));
                }
            }
            String err = knowledgeBaseService.addKnowledgeBase(dto);
            return err == null ? ApiResult.success(true, "创建成功") : ApiResult.error(err);
        } catch (Exception e) {
            return ApiResult.error("创建知识库失败：" + e.getMessage());
        }
    }

    /**
     * 更新知识库
     */
    @PutMapping
    public ApiResult<Boolean> updateKnowledgeBase(@RequestBody KnowledgeBaseDto dto) {
        try {
            String err = knowledgeBaseService.updateKnowledgeBase(dto);
            return err == null ? ApiResult.success(true, "更新成功") : ApiResult.error(err);
        } catch (Exception e) {
            return ApiResult.error("更新知识库失败：" + e.getMessage());
        }
    }

    /**
     * 删除知识库
     */
    @DeleteMapping("/{id}")
    public ApiResult<Boolean> deleteKnowledgeBase(@PathVariable Long id) {
        try {
            String err = knowledgeBaseService.deleteKnowledgeBase(id);
            return err == null ? ApiResult.success(true, "删除成功") : ApiResult.error(err);
        } catch (Exception e) {
            return ApiResult.error("删除知识库失败：" + e.getMessage());
        }
    }

    /**
     * 异步上传：提交任务获取 job_id
     */
    @PostMapping("/file/upload")
    public ApiResult<java.util.Map<String, Object>> uploadKnowledgeFileAsync(@RequestParam("knowledgeBaseId") Long knowledgeBaseId,
                                                                             @RequestParam("file") MultipartFile file) {
        try {
            java.util.Map<String, Object> data = knowledgeFileService.uploadKnowledgeFileAsync(knowledgeBaseId, file);
            return ApiResult.success(data);
        } catch (Exception e) {
            return ApiResult.error("提交异步任务失败：" + e.getMessage());
        }
    }

    /**
     * 异步查询：根据 job_id 查询状态，若完成则拉取结果并入库
     */
    @GetMapping("/file/asyncStatus")
    public ApiResult<KnowledgeFileDto> queryAsyncStatus(@RequestParam("jobId") String jobId) {
        try {
            // 改为只查询数据库状态，不再触发第三方拉取与入库
            KnowledgeFileDto dto = knowledgeFileService.queryStatusFromDb(jobId);
            if (dto == null) {
                return ApiResult.error(202, "processing");
            }
            return ApiResult.success(dto);
        } catch (Exception e) {
            return ApiResult.error("查询失败：" + e.getMessage());
        }
    }

    /**
     * 手动上传：原文件 + content_list 文件 + markdown 文件
     * 原文件存放到 knowledge_file/source_file，
     * content_list 与 markdown 存放到 knowledge_file/miner_file/<uuid>/ 下，uuid 作为 miner_id。
     */
    @PostMapping("/file/uploadManual")
    public ApiResult<KnowledgeFileDto> uploadManualKnowledgeFile(
            @RequestParam("knowledgeBaseId") Long knowledgeBaseId,
            @RequestPart("sourceFile") MultipartFile sourceFile,
            @RequestPart(value = "contentListFile", required = false) MultipartFile contentListFile,
            @RequestPart(value = "markdownFile", required = false) MultipartFile markdownFile
    ) {
        try {
            KnowledgeFileDto dto = knowledgeFileService.uploadManualKnowledgeFile(
                    knowledgeBaseId, sourceFile, contentListFile, markdownFile);
            return ApiResult.success(dto, "上传成功");
        } catch (Exception e) {
            return ApiResult.error("上传失败：" + e.getMessage());
        }
    }

    /**
     * 删除知识库文件
     */
    @DeleteMapping("/file/{id}")
    public ApiResult<Boolean> deleteKnowledgeFile(@PathVariable Long id) {
        try {
            boolean ok = knowledgeFileService.deleteKnowledgeFile(id);
            return ok ? ApiResult.success(true, "删除成功") : ApiResult.error("记录不存在");
        } catch (Exception e) {
            return ApiResult.error("删除失败：" + e.getMessage());
        }
    }

    /**
     * 根据知识库ID获取文件列表
     */
    @GetMapping("/file/list")
    public ApiResult<List<KnowledgeFileDto>> listKnowledgeFiles(@RequestParam("knowledgeBaseId") Long knowledgeBaseId) {
        try {
            List<KnowledgeFileDto> list = knowledgeFileService.getFiles(knowledgeBaseId);

            // 根据业务规则补充状态字段
            LocalDateTime now = LocalDateTime.now();
            for (KnowledgeFileDto dto : list) {
                Integer status;
                String graphmlPath = dto.getGraphmlPath();

                boolean hasGraphmlLink = graphmlPath != null && graphmlPath.startsWith("http");
                if (hasGraphmlLink) {
                    status = 0;
                } else {
                    LocalDateTime createTime = dto.getCreateTime();
                    if (createTime == null) {
                        // 无创建时间信息，默认识别中
                        status = 1;
                    } else {
                        long hours = Duration.between(createTime, now).toHours();
                        if (hours > 1) {
                            status = 2;
                        } else {
                            status = 1;
                        }
                    }
                }
                dto.setStatus(status);
            }
            return ApiResult.success(list);
        } catch (Exception e) {
            return ApiResult.error("查询失败：" + e.getMessage());
        }
    }

    /**
     * 更新知识库文件的 GraphML 路径
     */
    @PutMapping("/file/graphml")
    public ApiResult<Boolean> updateKnowledgeFileGraphmlPath(@RequestBody KnowledgeFileDto dto) {
        try {
            String err = knowledgeFileService.updateGraphmlPath(dto.getId(), dto.getGraphmlPath());
            return err == null ? ApiResult.success(true, "更新成功") : ApiResult.error(err);
        } catch (Exception e) {
            return ApiResult.error("更新失败：" + e.getMessage());
        }
    }

    /**
     * 代理调用 Lightrag 上传接口：
     * - 先检查最近1小时内是否存在 graphml_path 为空或未生成链接的记录，若有则返回系统繁忙
     * - 否则将文件转发到第三方接口，并返回其原始结果
     */
    @PostMapping("/file/lightragUpload")
    public ApiResult<java.util.Map<String, Object>> lightragUpload(@RequestParam("workspace") Long workspace,
                                                                   @RequestPart(value = "markdownFile", required = false) MultipartFile markdownFile) {
        try {
            if (markdownFile == null || markdownFile.isEmpty()) {
                return ApiResult.error("文件不能为空");
            }
            java.time.LocalDateTime threshold = java.time.LocalDateTime.now().minusHours(1);
            int pending = knowledgeFileMapper.countGraphmlPendingWithin1h(threshold);
            if (pending > 0) {
                return ApiResult.error(429, "系统繁忙，请稍后重试");
            }

            org.springframework.util.LinkedMultiValueMap<String, Object> body = new org.springframework.util.LinkedMultiValueMap<>();
            body.add("file", new org.springframework.core.io.ByteArrayResource(markdownFile.getBytes()) {
                @Override
                public String getFilename() {
                    String name = markdownFile.getOriginalFilename();
                    return (name == null || name.isBlank()) ? "source.md" : name;
                }
            });
            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.setContentType(org.springframework.http.MediaType.MULTIPART_FORM_DATA);
            org.springframework.http.HttpEntity<org.springframework.util.MultiValueMap<String, Object>> req = new org.springframework.http.HttpEntity<>(body, headers);
            java.net.URI uri = java.net.URI.create(lightragProperties.getBaseUrl() + lightragProperties.getUploadPath()
                    + "?workspace=" + workspace + "&force_new=false");

            org.springframework.web.client.RestTemplate restTemplate = new org.springframework.web.client.RestTemplate();
            org.springframework.http.ResponseEntity<String> resp = restTemplate.postForEntity(uri, req, String.class);
            if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
                return ApiResult.error("第三方接口调用失败");
            }
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            java.util.Map<String, Object> data = mapper.readValue(resp.getBody(), java.util.Map.class);
            return ApiResult.success(data);
        } catch (Exception e) {
            return ApiResult.error("调用失败：" + e.getMessage());
        }
    }

    /**
     * 批量更新知识库排序
     */
    @PutMapping("/sort/batch")
    public ApiResult<Boolean> updateKnowledgeBaseSort(@RequestBody java.util.List<com.llm.nlp.dto.integrity.KnowledgeBaseDto> list) {
        try {
            knowledgeBaseService.updateSortBatch(list);
            return ApiResult.success(true, "更新成功");
        } catch (Exception e) {
            return ApiResult.error("更新失败：" + e.getMessage());
        }
    }

}