package com.integracao.trabalho.usuarios.config;

import com.integracao.trabalho.usuarios.security.UsuarioAutenticado;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Swagger em /swagger-ui.html com botão "Authorize" para colar o JWT da Auth API. */
@Configuration
public class OpenApiConfig {

    private static final String ESQUEMA = "jwtAuthApi";

    static {
        // O usuário logado é injetado a partir do token; não é parâmetro da requisição.
        SpringDocUtils.getConfig().addRequestWrapperToIgnore(UsuarioAutenticado.class);
    }

    @Bean
    public OpenAPI usuarioOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("API Usuário")
                        .version("1.0.0")
                        .description("Lado do doador: seguir instituições e receber os avisos de novas "
                                + "campanhas. Faça login Digest na Auth API (POST /auth/login), "
                                + "copie o access_token e clique em Authorize."))
                .components(new Components().addSecuritySchemes(ESQUEMA, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("JWT HS256 emitido pela Auth API após autenticação HTTP Digest")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA));
    }
}
