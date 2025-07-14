package com.llm.nlp.dto.integrity;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class GroupWithUsersDto {
    private Long id;
    private String groupName;
    private String groupDescription;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private List<UserInfo> users; // 分组下的用户列表
    
    @Data
    public static class UserInfo {
        private Long id;
        private String username;
        private String email;
        private String phone;
        private Integer status;
        private Integer isAdmin;
    }
} 