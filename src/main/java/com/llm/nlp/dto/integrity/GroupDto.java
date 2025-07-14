package com.llm.nlp.dto.integrity;

import lombok.Data;
import java.util.List;

@Data
public class GroupDto {
    private Long id;
    private String groupName; // 分组名称
    private String groupDescription; // 分组描述
    private List<Long> userIds; // 绑定的用户ID列表
} 