package com.llm.nlp.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "graph.service")
public class GraphServiceProperties {
    /** Graph service base url, e.g. http://36.134.37.53:1010 */
    private String baseUrl;
    /** Build api path, default /build-graph */
    private String buildPath = "/build-graph";
    /** Download graph prefix, default /graphml/ */
    private String graphmlPrefix = "/graphml/";

    public String getBaseUrl() {
        return (baseUrl == null || baseUrl.isBlank()) ? "http://36.134.37.53:1010" : baseUrl;
    }
}
