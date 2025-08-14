package com.llm.nlp.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "lightrag")
public class LightragProperties {
    /** Base url, e.g. https://llmapi.jszfti.com/lightrag */
    private String baseUrl;
    /** Upload path, default: /documents/upload */
    private String uploadPath = "/documents/upload";
    /** Track status prefix, e.g. /documents/track_status/ */
    private String trackStatusPrefix = "/documents/track_status/";
}


