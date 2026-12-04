package com.miguelsouza.pagamentos.config;

import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableFeignClients(
        basePackages = "com.miguelsouza.pagamentos.client"
)
public class FeignConfig {
}
