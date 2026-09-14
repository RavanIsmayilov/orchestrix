package com.ravan.orchestrix.common.config;

import com.ravan.orchestrix.common.security.JwtAuthFilter;
import com.ravan.orchestrix.common.security.RateLimitFilter;
import com.ravan.orchestrix.worker.security.ApiKeyAuthFilter;
import jakarta.servlet.Filter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FilterRegistrationConfig {

    @Bean
    public FilterRegistrationBean<Filter> disableAutoJwtFilterRegistration(JwtAuthFilter filter) {
        return disabled(filter);
    }

    @Bean
    public FilterRegistrationBean<Filter> disableAutoApiKeyFilterRegistration(ApiKeyAuthFilter filter) {
        return disabled(filter);
    }

    @Bean
    public FilterRegistrationBean<Filter> disableAutoRateLimitFilterRegistration(RateLimitFilter filter) {
        return disabled(filter);
    }

    private FilterRegistrationBean<Filter> disabled(Filter filter) {
        FilterRegistrationBean<Filter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }
}
