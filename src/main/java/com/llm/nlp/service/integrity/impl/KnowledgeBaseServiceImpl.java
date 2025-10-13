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

    @Resource
    private com.llm.nlp.service.integrity.GroupService groupService;

    @Resource
    private com.llm.nlp.mapper.integrity.CsKnowledgeGroupMapper csKnowledgeGroupMapper;

    @Override
    @Transactional
    public String addKnowledgeBase(KnowledgeBaseDto dto) {
        if (dto == null || !StringUtils.hasText(dto.getName())) {
            return "知识库名称不能为空";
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
        // 如果不是管理员，需要查询用户自己的知识库和所在分组分配的知识库
        java.util.Set<Long> accessibleKnowledgeIds = new java.util.HashSet<>();

        // 1. 获取用户自己创建的知识库
        List<KnowledgeBaseDto> userKnowledgeBases = knowledgeBaseMapper.selectAll(name, userId);
        for (KnowledgeBaseDto kb : userKnowledgeBases) {
            accessibleKnowledgeIds.add(kb.getId());
        }

        // 2. 获取用户所属分组的知识库
        if (userId != null) {
            com.llm.nlp.entity.integrity.Group userGroup = groupService.getGroupByUserId(userId);
            if (userGroup != null) {
                List<Long> groupKnowledgeIds = csKnowledgeGroupMapper.selectKnowledgeIdsByGroupId(userGroup.getId());
                accessibleKnowledgeIds.addAll(groupKnowledgeIds);
            }
        }

        // 3. 根据知识库ID列表查询完整信息
        if (accessibleKnowledgeIds.isEmpty()) {
            return java.util.Collections.emptyList();
        }

        List<Long> idList = new java.util.ArrayList<>(accessibleKnowledgeIds);
        List<KnowledgeBaseDto> allAccessibleKbs = knowledgeBaseMapper.selectByIds(idList);

        // 4. 如果有名称过滤条件，进行过滤
        if (name != null && !name.trim().isEmpty()) {
            String filterName = name.trim().toLowerCase();
            return allAccessibleKbs.stream()
                    .filter(kb -> kb.getName() != null && kb.getName().toLowerCase().contains(filterName))
                    .collect(java.util.stream.Collectors.toList());
        }

        return allAccessibleKbs;
    }

    @Override
    @Transactional
    public void updateSortBatch(java.util.List<KnowledgeBaseDto> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        knowledgeBaseMapper.updateSortBatch(list);
    }
} 