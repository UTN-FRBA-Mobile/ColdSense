package com.coldwatch.backend.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * El simulador ve y modifica las heladeras de todos los usuarios, así que /simulador/**
 * solo se puede usar desde esta PC, aunque se mande un token válido.
 * Va como interceptor (y no en el filtro) para que mire la misma ruta que Spring usa para elegir el endpoint.
 */
@Configuration
public class SimuladorConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                if (!FirebaseAuthenticationFilter.esDeLaMismaPc(request)) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                            "El simulador solo se puede usar desde esta PC");
                }
                return true;
            }
        }).addPathPatterns("/simulador/**");
    }
}
