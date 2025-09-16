package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.integrity.TemplateDto;
import com.llm.nlp.service.integrity.CsTemplateService;
import com.llm.nlp.util.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/integrity/template")
public class TemplateController {

    @Resource
    private CsTemplateService csTemplateService;

    @Resource
    private JwtUtil jwtUtil;

    @PostMapping
    public ApiResult<Boolean> add(@RequestBody TemplateDto dto, HttpServletRequest request) {
        setCreatedByFromToken(dto, request);
        boolean ok = csTemplateService.add(dto);
        return ok ? ApiResult.success(true, "创建成功") : ApiResult.error("创建失败");
    }

    @PutMapping
    public ApiResult<Boolean> update(@RequestBody TemplateDto dto, HttpServletRequest request) {
        setCreatedByFromToken(dto, request);
        boolean ok = csTemplateService.update(dto);
        return ok ? ApiResult.success(true, "更新成功") : ApiResult.error("更新失败");
    }

    @DeleteMapping("/{id}")
    public ApiResult<Boolean> delete(@PathVariable Long id) {
        boolean ok = csTemplateService.delete(id);
        return ok ? ApiResult.success(true, "删除成功") : ApiResult.error("删除失败");
    }

    @GetMapping("/{id}")
    public ApiResult<com.llm.nlp.dto.integrity.TemplateDto> getById(@PathVariable Long id) {
        return ApiResult.success(csTemplateService.getById(id));
    }

    @GetMapping("/list")
    public ApiResult<List<com.llm.nlp.dto.integrity.TemplateDto>> list(@RequestParam(required = false) String templateType,
                                            @RequestParam(required = false) String templateName,
                                            @RequestParam(required = false) String category,
                                            @RequestParam(required = false) Integer isEnabled,
                                            HttpServletRequest request) {
        Integer createdBy = getUserIdFromToken(request);
        return ApiResult.success(csTemplateService.list(templateType, templateName, category, isEnabled, createdBy));
    }

    private void setCreatedByFromToken(TemplateDto dto, HttpServletRequest request) {
        Integer uid = getUserIdFromToken(request);
        if (uid != null) {
            dto.setCreatedBy(uid);
        }
    }

    private Integer getUserIdFromToken(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            Claims claims = jwtUtil.getClaimsFromToken(token);
            Object uid = claims.get("userId");
            if (uid != null) {
                return Integer.parseInt(uid.toString());
            }
        }
        return null;
    }
}


