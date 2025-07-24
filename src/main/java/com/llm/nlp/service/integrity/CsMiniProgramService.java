package com.llm.nlp.service.integrity;

import com.llm.nlp.entity.integrity.CsMiniProgram;
import java.util.List;

public interface CsMiniProgramService {

    /**
     * 创建小程序
     */
    String addMiniProgram(CsMiniProgram miniProgram);

    /**
     * 更新小程序
     */
    String updateMiniProgram(CsMiniProgram miniProgram);

    /**
     * 删除小程序
     */
    String deleteMiniProgram(Long id);

    /**
     * 获取单个
     */
    CsMiniProgram getById(Long id);

    /**
     * 根据名称模糊查询全部小程序
     * @param name 名称（模糊匹配），可为空
     */
    List<CsMiniProgram> listAll(String name);
} 