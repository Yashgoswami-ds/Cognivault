
package com.cognivault.security;

import com.cognivault.user.service.CustomUserDetailsService;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String header = request.getHeader("Authorization");

        System.out.println("=== JWT DEBUG START ===");
        System.out.println("Request URI: " + request.getRequestURI());
        System.out.println("Authorization present: " + (header != null));
        System.out.println("Bearer prefix: " +
                (header != null && header.startsWith("Bearer ")));

        if (header == null || !header.startsWith("Bearer ")) {
            System.out.println("JWT DEBUG: Missing/invalid header");
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(7);

        try {
            String email = jwtService.extractEmail(token);
            System.out.println("JWT DEBUG: Email extracted");

            if (email != null &&
                    SecurityContextHolder.getContext().getAuthentication() == null) {

                UserDetails user =
                        userDetailsService.loadUserByUsername(email);

                System.out.println("JWT DEBUG: User loaded");

                boolean valid = jwtService.isAccessTokenValid(token, user);
                System.out.println("JWT DEBUG: Token valid = " + valid);

                if (valid) {
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                    user, null, user.getAuthorities()
                            );

                    authentication.setDetails(
                            new WebAuthenticationDetailsSource()
                                    .buildDetails(request)
                    );

                    SecurityContextHolder.getContext()
                            .setAuthentication(authentication);

                    System.out.println("JWT DEBUG: Authentication successful");
                }
            }

        } catch (io.jsonwebtoken.JwtException |
                 org.springframework.security.core.userdetails.UsernameNotFoundException ex) {

            System.out.println("JWT DEBUG ERROR: " +
                    ex.getClass().getSimpleName());

            SecurityContextHolder.clearContext();
        }

        System.out.println("=== JWT DEBUG END ===");

        filterChain.doFilter(request, response);
    }
}
