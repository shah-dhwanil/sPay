package com.itzdhwanil.spay.security;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.SignatureException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final CustomUserDetailsService customUserDetailsService;
    private final JwtUtil jwtUtil;

    @Autowired
    public JwtAuthenticationFilter(CustomUserDetailsService customUserDetailsService, JwtUtil jwtUtil) {
        this.customUserDetailsService = customUserDetailsService;
        this.jwtUtil = jwtUtil;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        
        // Skip token validation for public endpoints
        String requestURI = request.getRequestURI();
        String method = request.getMethod();
        if (requestURI.startsWith("/api/v1/auth/") || 
            requestURI.startsWith("/api-docs") || 
            requestURI.startsWith("/swagger-ui") ||
            (method.equals("POST") && requestURI.equals("/api/v1/users"))) {
            filterChain.doFilter(request, response);
            return;
        }
        
        final String authHeader = request.getHeader("Authorization");
        System.out.println("Auth Header: " + authHeader);
        // Check if Authorization header exists
        if (authHeader == null) {
            request.setAttribute("jwtError", "Missing Authorization header");
            filterChain.doFilter(request, response);
            return;
        }
        
        // Check if Authorization header has correct format
        if (!authHeader.startsWith("Bearer ")) {
            request.setAttribute("jwtError", "Invalid Authorization header format. Must start with 'Bearer '");
            filterChain.doFilter(request, response);
            return;
        }
        
        // Extract and validate token
        String jwt = authHeader.substring(7);  // Remove "Bearer " prefix
        if (jwt.isEmpty()) {
            request.setAttribute("jwtError", "Empty JWT token");
            filterChain.doFilter(request, response);
            return;
        }
        
        try {
            String username = jwtUtil.extractUsername(jwt);
            
            // If we found a username and there's no authentication in the SecurityContext
            if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                try {
                    UserDetails userDetails = this.customUserDetailsService.loadUserByUsername(username);
                    
                    // If token is valid, set up Spring Security authentication
                    if (jwtUtil.validateToken(jwt, userDetails)) {
                        UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                                userDetails, null, userDetails.getAuthorities());
                        
                        authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(authToken);
                    } else {
                        request.setAttribute("jwtError", "Invalid JWT token");
                    }
                } catch (UsernameNotFoundException e) {
                    request.setAttribute("jwtError", "User not found: " + e.getMessage());
                }
            }
        } catch (ExpiredJwtException e) {
            request.setAttribute("jwtError", "JWT token has expired");
            logger.error("JWT token has expired", e);
        } catch (MalformedJwtException e) {
            request.setAttribute("jwtError", "Invalid JWT token format");
            logger.error("Invalid JWT token format", e);
        } catch (SignatureException e) {
            request.setAttribute("jwtError", "Invalid JWT signature");
            logger.error("Invalid JWT signature", e);
        } catch (Exception e) {
            request.setAttribute("jwtError", "JWT token validation failed: " + e.getMessage());
            logger.error("JWT token validation failed", e);
        }
        
        filterChain.doFilter(request, response);
    }
}