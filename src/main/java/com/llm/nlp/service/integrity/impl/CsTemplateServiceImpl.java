package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.dto.integrity.TemplateDto;
import com.llm.nlp.entity.integrity.CsTemplate;
import com.llm.nlp.mapper.integrity.CsTemplateMapper;
import com.llm.nlp.service.integrity.CsTemplateService;
import jakarta.annotation.Resource;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CsTemplateServiceImpl implements CsTemplateService {

    @Resource
    private CsTemplateMapper csTemplateMapper;

    @Override
    @Transactional
    public boolean add(TemplateDto dto) {
        if (dto == null || dto.getTemplateName() == null) {
            return false;
        }
        if (csTemplateMapper.checkNameExists(dto.getTemplateName(), null) > 0) {
            throw new RuntimeException("模板名称已存在");
        }
        CsTemplate entity = new CsTemplate();
        BeanUtils.copyProperties(dto, entity);
        entity.setCreatedTime(LocalDateTime.now());
        entity.setUpdatedTime(LocalDateTime.now());
        return csTemplateMapper.insert(entity) > 0;
    }

    @Override
    @Transactional
    public boolean update(TemplateDto dto) {
        if (dto == null || dto.getId() == null) {
            return false;
        }
        if (dto.getTemplateName() != null && csTemplateMapper.checkNameExists(dto.getTemplateName(), dto.getId()) > 0) {
            throw new RuntimeException("模板名称已存在");
        }
        CsTemplate entity = new CsTemplate();
        BeanUtils.copyProperties(dto, entity);
        entity.setUpdatedTime(LocalDateTime.now());
        return csTemplateMapper.update(entity) > 0;
    }

    @Override
    @Transactional
    public boolean delete(Long id) {
        if (id == null) {
            return false;
        }
        return csTemplateMapper.deleteById(id) > 0;
    }

    @Override
    public com.llm.nlp.dto.integrity.TemplateDto getById(Long id) {
        if (id == null) {
            return null;
        }
        return csTemplateMapper.selectDtoById(id);
    }

    @Override
    public List<com.llm.nlp.dto.integrity.TemplateDto> list(String templateType, String templateName, String category, Integer isEnabled, Integer createdBy) {
        return csTemplateMapper.selectByFilter(templateType, templateName, category, isEnabled, createdBy);
    }
}


