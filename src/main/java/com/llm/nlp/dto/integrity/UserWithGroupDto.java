package com.llm.nlp.dto.integrity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class UserWithGroupDto {
    private Long id;
    private String username;
    private Integer status;
    private Integer isAdmin;
    private String email;
    private String phone;
    private Long groupId;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    
    // 分组信息
    private GroupInfo group;
    
    @Data
    public static class GroupInfo {
        private Long id;
        private String groupName;
        private String groupDescription;
    }
} 