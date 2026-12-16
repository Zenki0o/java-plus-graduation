package ru.practicum.ewm.request.client;

import feign.FeignException;
import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class FeignConfiguration {
    /**
     * A 4xx response is a business decision of the other service. It must not be replaced
     * by a technical fallback, otherwise the caller would hide a real rejection.
     */
    public static void rethrowBusiness(Throwable cause) {
        Throwable current = cause;
        for (int depth = 0; current != null && depth < 8; depth++) {
            if (current instanceof FeignException.FeignClientException rejection) {
                throw rejection;
            }
            current = current.getCause();
        }
    }

    @Bean
    RequestInterceptor sourceServiceHeader(@Value("${spring.application.name}") String serviceName) {
        return template -> template.header("X-Source-Service", serviceName);
    }
}
