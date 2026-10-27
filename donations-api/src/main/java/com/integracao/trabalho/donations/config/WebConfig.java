package com.integracao.trabalho.donations.config;

import com.integracao.trabalho.donations.security.AutenticacaoInterceptor;
import com.integracao.trabalho.donations.security.UsuarioAutenticadoArgumentResolver;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AutenticacaoInterceptor autenticacaoInterceptor;
    private final UsuarioAutenticadoArgumentResolver usuarioResolver;

    public WebConfig(AutenticacaoInterceptor autenticacaoInterceptor,
                     UsuarioAutenticadoArgumentResolver usuarioResolver) {
        this.autenticacaoInterceptor = autenticacaoInterceptor;
        this.usuarioResolver = usuarioResolver;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(autenticacaoInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**",
                        "/error");
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(usuarioResolver);
    }
}
