package com.llm.nlp.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Autowired
    private JwtInterceptor jwtInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/api/integrity/**")  // 拦截integrity包下的所有请求
                .excludePathPatterns("/api/integrity/user/login",
                        "/api/integrity/user/casdoor/login",
                        "/api/integrity/user/casdoor/token");  // 排除登录接口
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")  // 所有接口
                .allowedOriginPatterns("*")  // 允许访问的客户端域名模式（支持通配符）
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")  // 允许请求方法
                .maxAge(3600)  // 预检请求的缓存时间（秒）
                .allowedHeaders("*")  // 允许头部设置
                .allowCredentials(true);  // 允许发送cookie
    }

    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        // 注意：这里使用 addAllowedOriginPattern 而不是 addAllowedOrigin
        config.addAllowedOriginPattern("*");  // 支持域名通配符
        config.setAllowCredentials(true);  // 允许携带凭证
        config.addAllowedMethod("*");  // 允许所有HTTP方法
        config.addAllowedHeader("*");  // 允许所有请求头
        config.setMaxAge(3600L);  // 预检请求的有效期

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);  // 对所有接口生效

        return new CorsFilter(source);
    }

} 