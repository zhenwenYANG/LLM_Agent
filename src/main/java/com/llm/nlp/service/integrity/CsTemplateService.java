package com.llm.nlp.service.integrity;

import com.llm.nlp.dto.integrity.TemplateDto;
import com.llm.nlp.entity.integrity.CsTemplate;

import java.util.List;

public interface CsTemplateService {
    boolean add(TemplateDto dto);

    boolean update(TemplateDto dto);

    boolean delete(Long id);

    TemplateDto getById(Long id);

    List<TemplateDto> list(String templateType, String templateName, String category, Integer isEnabled, Integer createdBy);
}


