package com.integracao.trabalho.donations.security;

import com.integracao.trabalho.donations.exception.NaoAutenticadoException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/** Permite receber o usuário do token direto como parâmetro do controller. */
@Component
public class UsuarioAutenticadoArgumentResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return UsuarioAutenticado.class.equals(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        Object usuario = request == null ? null : request.getAttribute(AutenticacaoInterceptor.ATRIBUTO_USUARIO);
        if (usuario == null) {
            throw new NaoAutenticadoException("invalid_request", "Usuário não autenticado");
        }
        return usuario;
    }
}
