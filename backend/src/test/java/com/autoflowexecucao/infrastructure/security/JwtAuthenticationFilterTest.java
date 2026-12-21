package com.autoflowexecucao.infrastructure.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {
    @AfterEach
    void limparContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void autenticaBearerValidoComAutoridadeDaRole() throws Exception {
        JwtService jwt = mock(JwtService.class);
        JwtAuthenticationFilter filtro = new JwtAuthenticationFilter(jwt);
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        when(request.getHeader("Authorization")).thenReturn("Bearer  token-valido ");
        when(jwt.tokenValido("token-valido")).thenReturn(true);
        when(jwt.subject("token-valido")).thenReturn("usuario-1");
        when(jwt.role("token-valido")).thenReturn("ADMIN");

        filtro.doFilterInternal(request, response, chain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        assertEquals("usuario-1", authentication.getName());
        assertTrue(authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
        verify(chain).doFilter(request, response);
    }

    @Test
    void autenticaTokenSemRoleSemAutoridades() throws Exception {
        JwtService jwt = mock(JwtService.class);
        JwtAuthenticationFilter filtro = new JwtAuthenticationFilter(jwt);
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        when(request.getHeader("Authorization")).thenReturn("Bearer token");
        when(jwt.tokenValido("token")).thenReturn(true);
        when(jwt.subject("token")).thenReturn("usuario");

        filtro.doFilterInternal(request, response, chain);

        assertTrue(SecurityContextHolder.getContext().getAuthentication().getAuthorities().isEmpty());
        verify(chain).doFilter(request, response);
    }

    @Test
    void mantemContextoAnonimoParaCabecalhoAusenteOuNaoBearer() throws Exception {
        JwtService jwt = mock(JwtService.class);
        JwtAuthenticationFilter filtro = new JwtAuthenticationFilter(jwt);
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        when(request.getHeader("Authorization")).thenReturn("Basic credenciais");

        filtro.doFilterInternal(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(jwt);
        verify(chain).doFilter(request, response);
    }

    @Test
    void naoAutenticaBearerInvalidoEMantemFluxo() throws Exception {
        JwtService jwt = mock(JwtService.class);
        JwtAuthenticationFilter filtro = new JwtAuthenticationFilter(jwt);
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        when(request.getHeader("Authorization")).thenReturn("Bearer invalido");
        when(jwt.tokenValido("invalido")).thenReturn(false);

        filtro.doFilterInternal(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(jwt, never()).subject(anyString());
        verify(chain).doFilter(request, response);
    }
}
