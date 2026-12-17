package com.mhgjoker.education.security.filter;

import com.mhgjoker.education.security.common.constants.SecurityConstants;
import com.mhgjoker.education.security.common.utils.JwtTokenUtils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import io.jsonwebtoken.JwtException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final UserDetailsService userDetailsService;
    private final JwtTokenUtils jwtTokenUtils;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        String token = request.getHeader(SecurityConstants.TOKEN_HEADER);
        if(token == null || !token.startsWith(SecurityConstants.TOKEN_PREFIX)){
            SecurityContextHolder.clearContext();
            filterChain.doFilter(request,response);
            return;
        }
        try {
            String tokenValue = token.substring(SecurityConstants.TOKEN_PREFIX.length()).trim();
            String username = jwtTokenUtils.extractUsername(tokenValue);
            if(SecurityContextHolder.getContext().getAuthentication() == null && username != null){
                UsernamePasswordAuthenticationToken authenticationToken = null;
                UserDetails userDetails = userDetailsService.loadUserByUsername(username);
                if(userDetails != null && jwtTokenUtils.isTokenValid(tokenValue)
                        && jwtTokenUtils.isAccessToken(tokenValue)){
                    authenticationToken = jwtTokenUtils.getAuthentication(tokenValue,userDetails);

                    authenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                    SecurityContextHolder.getContext().setAuthentication(authenticationToken);
                }
            }
        } catch (JwtException | IllegalArgumentException | AuthenticationException exception) {
            SecurityContextHolder.clearContext();
        }
        filterChain.doFilter(request,response);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) throws ServletException {
        String uri = request.getRequestURI();
        // Tạo giáo viên nằm dưới /api/auth/ nhưng yêu cầu quyền ADMIN, nên vẫn phải đọc token.
        return uri.startsWith("/api/auth/") && !uri.startsWith("/api/auth/teacher-register");
    }
}
