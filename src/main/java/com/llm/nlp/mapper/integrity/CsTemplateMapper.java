package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.CsTemplate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CsTemplateMapper {

    int insert(CsTemplate template);

    int update(CsTemplate template);

    int deleteById(Long id);

    CsTemplate selectById(Long id);

    /**
     * 条件查询：支持按类型、名称、分类、启用状态、创建人等过滤
     */
    List<com.llm.nlp.dto.integrity.TemplateDto> selectByFilter(@Param("templateType") String templateType,
                                    @Param("templateName") String templateName,
                                    @Param("category") String category,
                                    @Param("isEnabled") Integer isEnabled,
                                    @Param("createdBy") Integer createdBy);

    /** 名称重复校验（排除自身） */
    Integer checkNameExists(@Param("templateName") String templateName, @Param("excludeId") Long excludeId);

    com.llm.nlp.dto.integrity.TemplateDto selectDtoById(Long id);

    /**
     * 根据ID列表批量查询模板DTO
     */
    List<com.llm.nlp.dto.integrity.TemplateDto> selectByIds(@Param("ids") List<Long> ids);
}


