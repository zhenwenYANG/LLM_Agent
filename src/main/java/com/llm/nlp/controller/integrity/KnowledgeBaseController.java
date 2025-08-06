package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.integrity.KnowledgeBaseDto;
import com.llm.nlp.dto.integrity.KnowledgeFileDto;
import com.llm.nlp.service.integrity.KnowledgeBaseService;
import com.llm.nlp.service.integrity.KnowledgeFileService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/integrity/knowledge-base")
public class KnowledgeBaseController {

    @jakarta.annotation.Resource
    private com.llm.nlp.service.integrity.MinioService minioService;

    private final KnowledgeBaseService knowledgeBaseService;
    private final KnowledgeFileService knowledgeFileService;

    @jakarta.annotation.Resource
    private com.llm.nlp.util.JwtUtil jwtUtil;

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
            // 解析当前登录用户ID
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
     * 知识库文件上传
     */
    @PostMapping("/file/upload")
    public ApiResult<KnowledgeFileDto> uploadKnowledgeFile(@RequestParam("knowledgeBaseId") Long knowledgeBaseId,
                                                @RequestParam("file") MultipartFile file) {
        try {
            KnowledgeFileDto dto = knowledgeFileService.uploadKnowledgeFile(knowledgeBaseId, file);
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
     * 替换 MinIO 上已存在的文件，保持原文件 URL 不变
     */
    @PostMapping("/file/replace")
    public ApiResult<Boolean> replaceKnowledgeFile(@RequestParam("url") String url,
                                                   @RequestParam("file") MultipartFile file) {
        try {
            if (url == null || url.isBlank()) {
                return ApiResult.error("url 不能为空");
            }
            if (file == null || file.isEmpty()) {
                return ApiResult.error("文件不能为空");
            }
            // 校验文件格式是否一致（根据扩展名）
            String oldExt = getFileExtension(url).toLowerCase();
            String newExt = getFileExtension(file.getOriginalFilename()).toLowerCase();
            if (!oldExt.equals(newExt)) {
                return ApiResult.error("文件格式不一致");
            }
            // 调用 MinIO 覆盖上传
            minioService.replaceObjectByUrl(url, file);
            return ApiResult.success(true, "替换成功");
        } catch (Exception e) {
            return ApiResult.error("替换失败：" + e.getMessage());
        }
    }

    private String getFileExtension(String path) {
        if (path == null || !path.contains(".")) {
            return "";
        }
        return path.substring(path.lastIndexOf('.') + 1);
    }
}
