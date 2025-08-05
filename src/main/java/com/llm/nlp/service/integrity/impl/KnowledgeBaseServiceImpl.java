package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.dto.integrity.KnowledgeBaseDto;
import com.llm.nlp.entity.integrity.CsKnowledgeBase;
import com.llm.nlp.mapper.integrity.CsKnowledgeBaseMapper;
import com.llm.nlp.service.integrity.KnowledgeBaseService;
import jakarta.annotation.Resource;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class KnowledgeBaseServiceImpl implements KnowledgeBaseService {

    @Resource
    private CsKnowledgeBaseMapper knowledgeBaseMapper;

    @Resource
    private com.llm.nlp.mapper.integrity.CsKnowledgeFileMapper knowledgeFileMapper;

    @Override
    @Transactional
    public String addKnowledgeBase(KnowledgeBaseDto dto) {
        if (dto == null || !StringUtils.hasText(dto.getName())) {
            return "知识库名称不能为空";
        }
        // 检查名称重复
        if (knowledgeBaseMapper.checkNameExists(dto.getName(), null) > 0) {
            return "知识库名称已存在";
        }

        CsKnowledgeBase kb = new CsKnowledgeBase();
        BeanUtils.copyProperties(dto, kb);
        kb.setCreateTime(LocalDateTime.now());

        return knowledgeBaseMapper.insert(kb) > 0 ? null : "创建失败";
    }

    @Override
    @Transactional
    public String updateKnowledgeBase(KnowledgeBaseDto dto) {
        if (dto == null || dto.getId() == null || !StringUtils.hasText(dto.getName())) {
            return "知识库ID和名称不能为空";
        }
        // 检查是否重复 (排除当前 id)
        if (knowledgeBaseMapper.checkNameExists(dto.getName(), dto.getId()) > 0) {
            return "知识库名称已存在";
        }

        CsKnowledgeBase kb = new CsKnowledgeBase();
        BeanUtils.copyProperties(dto, kb);

        return knowledgeBaseMapper.update(kb) > 0 ? null : "更新失败";
    }

    @Override
    @Transactional
    public String deleteKnowledgeBase(Long id) {
        if (id == null) {
            return "ID 不能为空";
        }
        // 校验是否已绑定文件
        if (knowledgeFileMapper.selectByKnowledgeBaseId(id).size() > 0) {
            return "该知识库已绑定文件，无法删除";
        }
        return knowledgeBaseMapper.deleteById(id) > 0 ? null : "删除失败";
    }

    @Override
    public List<KnowledgeBaseDto> getKnowledgeBases(String name, Long userId) {
        return knowledgeBaseMapper.selectAll(name, userId);
    }
} 