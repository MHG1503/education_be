package com.mhgjoker.education.security.common.utils;

import com.mhgjoker.education.security.common.constants.SecurityConstants;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.UserDetails;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import org.springframework.stereotype.Component;

@Slf4j
@Component
public class JwtTokenUtils {

    private final SecretKey secretKey;

    public JwtTokenUtils(@Value("${security.jwt.secret}") String secret) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String createAccessToken(UserDetails userDetails){
        return createToken(userDetails, SecurityConstants.ACCESS_TOKEN_EXPIRATION_SECONDS,
                SecurityConstants.ACCESS_TOKEN_TYPE);
    }

    public String createRefreshToken(UserDetails userDetails){
        return createToken(userDetails, SecurityConstants.REFRESH_TOKEN_EXPIRATION_SECONDS,
                SecurityConstants.REFRESH_TOKEN_TYPE);
    }

    private String createToken(UserDetails userDetails, long expirationSeconds, String tokenType){
        final Date createDate = new Date();
        final Date expirationDate = new Date(createDate.getTime() + expirationSeconds * 1000);

        return Jwts
                .builder()
                .signWith(secretKey)
                .claim(SecurityConstants.ROLE_CLAIMS,String.join(",",
                        userDetails
                                .getAuthorities()
                                .stream().map(GrantedAuthority::getAuthority).toList()))
                .claim(SecurityConstants.TOKEN_TYPE_CLAIM, tokenType)
                .setIssuer("education")
                .setSubject(userDetails.getUsername())
                .setIssuedAt(createDate)
                .setExpiration(expirationDate)
                .compact();
    }

    public boolean isTokenValid(String token){
        return !isTokenExpiration(token);
    }

    public boolean isAccessToken(String token) {
        return SecurityConstants.ACCESS_TOKEN_TYPE.equals(
                extractAllClaims(token).get(SecurityConstants.TOKEN_TYPE_CLAIM, String.class));
    }

    public boolean isRefreshToken(String token) {
        return SecurityConstants.REFRESH_TOKEN_TYPE.equals(
                extractAllClaims(token).get(SecurityConstants.TOKEN_TYPE_CLAIM, String.class));
    }

    private boolean isTokenExpiration(String token){
        Date expirationDate = extractExpirationDate(token);
        return expirationDate.before(new Date());
    }

    private Date extractExpirationDate(String token){
        Claims claims = extractAllClaims(token);
        return claims.getExpiration();
    }

    public String extractUsername(String token){
        Claims claims = extractAllClaims(token);
        return claims.getSubject();
    }

    private Claims extractAllClaims(String token){
        return Jwts
                .parserBuilder()
                .setSigningKey(secretKey)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    private List<GrantedAuthority> getAuthorities(Claims claims){
        String role = (String) claims.get(SecurityConstants.ROLE_CLAIMS);
        return AuthorityUtils.commaSeparatedStringToAuthorityList(role);
    }

    public UsernamePasswordAuthenticationToken getAuthentication(String token, UserDetails userDetails){
        Claims claims = extractAllClaims(token);
        List<GrantedAuthority> authorities = getAuthorities(claims);
        String username = claims.getSubject();
        return new UsernamePasswordAuthenticationToken(userDetails,null,authorities
        );
    }
}
