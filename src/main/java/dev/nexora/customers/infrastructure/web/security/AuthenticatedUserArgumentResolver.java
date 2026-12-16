package dev.nexora.customers.infrastructure.web.security;

import java.util.UUID;

import org.springframework.core.MethodParameter;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

public class AuthenticatedUserArgumentResolver implements HandlerMethodArgumentResolver {

    private static final String EMAIL_CLAIM = "email";

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return AuthenticatedUser.class.equals(parameter.getParameterType());
    }

    @Override
    public AuthenticatedUser resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        Jwt token = currentToken();
        return new AuthenticatedUser(subjectOf(token), emailOf(token));
    }

    private static Jwt currentToken() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
            return jwtAuthentication.getToken();
        }
        throw new IllegalStateException("rota exige AuthenticatedUser mas a requisicao nao veio com JWT");
    }

    private static UUID subjectOf(Jwt token) {
        try {
            return UUID.fromString(token.getSubject());
        } catch (IllegalArgumentException | NullPointerException invalid) {
            throw new UnusableTokenException("o token nao traz a claim sub como UUID");
        }
    }

    private static String emailOf(Jwt token) {
        String email = token.getClaimAsString(EMAIL_CLAIM);
        if (email == null || email.isBlank()) {
            throw new UnusableTokenException("o token nao traz a claim email");
        }
        return email;
    }
}
