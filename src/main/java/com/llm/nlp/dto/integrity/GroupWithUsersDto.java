package com.llm.nlp.dto.integrity;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
public class GroupWithUsersDto {
    private Long id;
    private String groupName;
    private String groupDescription;
    /**
     * 智能体绑定状态：0 不限（全部智能体），1 指定
     */
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private List<UserInfo> users; // 分组下的用户列表
    private List<AgentSimpleDto> agents;
    
    @Data
    public static class UserInfo {
        private Long id;
        private String username;
        private String email;
        private String phone;
        private Integer status;
        private Integer isAdmin;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AgentSimpleDto {
        private Long id;
        private String name;
    }
} 