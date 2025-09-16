package com.llm.nlp.dto.integrity;

import com.llm.nlp.entity.integrity.CsConfig;
import com.llm.nlp.entity.integrity.CsMcpConfig;
import com.llm.nlp.entity.integrity.CsMiniProgram;
import com.llm.nlp.entity.integrity.ProviderModel;
import com.llm.nlp.entity.integrity.CsAgentModelConfig;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class DeskDataDto {

    /**
     * 根据用户查询的智能体列表
     */
    private List<AgentWithBindingsDto> userAgents;

    /**
     * 全局配置
     */
    private CsConfig setting;

    /**
     * 供应商列表（包含模型信息）
     */
    private List<ProviderWithModelsDto> providers;

    /**
     * MCP服务配置
     */
    private CsMcpConfig mcpServers;

    /**
     * 知识库列表（包含文件信息）
     */
    private List<KnowledgeBaseWithFilesDto> knowledgeBases;

    /**
     * 小程序列表
     */
    private List<CsMiniProgram> minApps;

    /**
     * 扩展的智能体DTO
     */
    @Data
    public static class AgentWithBindingsDto {
        private Long id;
        private String name;
        private String imageUrl;
        private String description;
        private String prompt;
        private List<GroupInfo> groups;
        
        /**
         * 智能体绑定的知识库列表
         */
        private List<KnowledgeBaseDto> knowledgeBases;
        
        /**
         * 智能体绑定的MCP服务ID列表
         */
        private List<String> mcpIds;
        
        /**
         * 智能体的模型配置
         */
        private CsAgentModelConfig modelConfig;
        
        /**
         * 智能体绑定的模板列表
         */
        private List<TemplateDto> templates;

        @Data
        public static class GroupInfo {
            private Long id;
            private String groupName;
        }
    }

    /**
     * 扩展的供应商DTO，包含模型列表
     */
    @Data
    public static class ProviderWithModelsDto {
        private Long id;
        private String name;
        private Integer status;
        private String type;
        private String apiKey;
        private String apiHost;
        private String imageUrl;    // 图片地址
        private LocalDateTime createTime;

        /**
         * 该供应商下的模型列表
         */
        private List<ProviderModel> models;
    }

    /**
     * 扩展的知识库DTO，包含文件列表
     */
    @Data
    public static class KnowledgeBaseWithFilesDto {
        private Long id;
        private String name;
        private Long embedModelId;
        private Long embedProviderId;
        private String embedProvider;
        private String embedModelKey;
        private String embedModelName;
        private Long rerankModelId;
        private Long rerankProviderId;
        private String rerankProvider;
        private String rerankModelKey;
        private String rerankModelName;
        private Integer chunk;
        private Integer overlap;
        private String description;
        private LocalDateTime createTime;

        /**
         * 知识库文件列表
         */
        private List<KnowledgeFileDto> files;
    }
} 