package com.apipulse.common;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Answers the hosting platform's liveness probes before Spring MVC and
 * Spring Security initialize application controllers and JPA dependencies.
 * The probe is deliberately independent of PostgreSQL.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class PlatformHealthFilter implements Filter {

    private static final byte[] RESPONSE = "{\"status\":\"UP\"}".getBytes(java.nio.charset.StandardCharsets.UTF_8);

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        String path = httpRequest.getRequestURI().substring(httpRequest.getContextPath().length());

        if ("GET".equalsIgnoreCase(httpRequest.getMethod())
                && ("/".equals(path) || "/healthz".equals(path))) {
            HttpServletResponse httpResponse = (HttpServletResponse) response;
            httpResponse.setStatus(HttpServletResponse.SC_OK);
            httpResponse.setContentType("application/json");
            httpResponse.setCharacterEncoding("UTF-8");
            httpResponse.setContentLength(RESPONSE.length);
            httpResponse.getOutputStream().write(RESPONSE);
            return;
        }

        chain.doFilter(request, response);
    }
}
