package io.github.javamastery.flagship.catalog;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.ShallowEtagHeaderFilter;

@Configuration(proxyBeanMethods = false)
class CatalogHttpCache {
    @Bean
    FilterRegistrationBean<ShallowEtagHeaderFilter> catalogEtagFilter() {
        var filter = new ShallowEtagHeaderFilter();
        var registration = new FilterRegistrationBean<>(filter);
        // Enable the registration only after scoping it to the public catalog routes.
        registration.setEnabled(false);
        return registration;
    }
}
