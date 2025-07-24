package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.entity.integrity.CsMiniProgram;
import com.llm.nlp.service.integrity.CsMiniProgramService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/integrity/mini-program")
public class CsMiniProgramController {

    @Resource
    private CsMiniProgramService miniProgramService;

    /**
     * 创建小程序
     */
    @PostMapping
    public ApiResult<Boolean> add(@RequestBody CsMiniProgram miniProgram) {
        String err = miniProgramService.addMiniProgram(miniProgram);
        return err == null ? ApiResult.success(true, "创建成功") : ApiResult.error(err);
    }

    /**
     * 更新小程序
     */
    @PutMapping("/{id}")
    public ApiResult<Boolean> update(@PathVariable Long id, @RequestBody CsMiniProgram miniProgram) {
        miniProgram.setId(id);
        String err = miniProgramService.updateMiniProgram(miniProgram);
        return err == null ? ApiResult.success(true, "更新成功") : ApiResult.error(err);
    }

    /**
     * 删除小程序
     */
    @DeleteMapping("/{id}")
    public ApiResult<Boolean> delete(@PathVariable Long id) {
        String err = miniProgramService.deleteMiniProgram(id);
        return err == null ? ApiResult.success(true, "删除成功") : ApiResult.error(err);
    }

    /**
     * 列表查询
     */
    @GetMapping("/list")
    public ApiResult<List<CsMiniProgram>> list(@RequestParam(required = false) String name) {
        return ApiResult.success(miniProgramService.listAll(name));
    }
} 