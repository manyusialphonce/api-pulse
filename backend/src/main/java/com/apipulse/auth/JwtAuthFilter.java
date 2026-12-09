package com.apipulse.auth;

import jakarta.servlet.FilterChain; import jakarta.servlet.ServletException; import jakarta.servlet.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken; import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component; import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException; import java.util.List;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {
    private final JwtService jwt; public JwtAuthFilter(JwtService jwt){this.jwt=jwt;}
    @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
        String header=req.getHeader("Authorization");
        if(header!=null && header.startsWith("Bearer ")) {
            try { var auth=new UsernamePasswordAuthenticationToken(jwt.subject(header.substring(7)), null, List.of()); SecurityContextHolder.getContext().setAuthentication(auth); }
            catch(Exception ignored) { SecurityContextHolder.clearContext(); }
        }
        chain.doFilter(req,res);
    }
}
