package com.amr.security;

import com.amr.util.AppConstants;
import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class JwtAuthorizationFilter extends OncePerRequestFilter {
    private final JwtTokenService jwtTokenService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (request.getMethod().equalsIgnoreCase(AppConstants.OPTIONS_HTTP_METHOD)) {
            response.setStatus(HttpStatus.OK.value());
        } else {
            String authorizationHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (authorizationHeader == null || !authorizationHeader.startsWith(AppConstants.TOKEN_PREFIX)) {
                filterChain.doFilter(request, response);
                return;
            }
            String token = authorizationHeader.substring(AppConstants.TOKEN_PREFIX.length());
            String email = jwtTokenService.getSubjectFromToken(token);
            if (jwtTokenService.isTokenValid(email, token) &&
                    SecurityContextHolder.getContext().getAuthentication() == null) {
                List<GrantedAuthority> authorities = jwtTokenService.getAuthoritiesFromToken(token);
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(email, null, authorities);
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } else {
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }

    @Service
    public static class JwtTokenService {
        @Value("jwt.secret")
        private String jwtSecret;

        public String generateToken(UserPrincipal userPrincipal) {
            String[] claims = getClaimsFromUser(userPrincipal);
            return JWT.create()
                    .withSubject(userPrincipal.getUsername())
                    .withArrayClaim(AppConstants.AUTHORITIES, claims)
                    .withIssuedAt(new Date())
                    .withExpiresAt(new Date(System.currentTimeMillis() + AppConstants.JWT_EXPIRATION_2Wk))
                    .sign(Algorithm.HMAC512(jwtSecret.getBytes()));
        }

        public List<GrantedAuthority> getAuthoritiesFromToken(String token) {
            String[] claims = getClaimsFromToken(token);
            return Arrays.stream(claims).map(SimpleGrantedAuthority::new).collect(Collectors.toList());
        }

        public String getSubjectFromToken(String token) {
            JWTVerifier jwtVerifier = getJwtVerifier();
            return jwtVerifier.verify(token).getSubject();
        }

        public Boolean isTokenValid(String email, String token) {
            JWTVerifier jwtVerifier = getJwtVerifier();
            return StringUtils.isNotEmpty(email) && !isTokenExpired(jwtVerifier, token);
        }

        private Boolean isTokenExpired(JWTVerifier jwtVerifier, String token) {
            Date expiration = jwtVerifier.verify(token).getExpiresAt();
            return expiration.before(new Date());
        }

        private String[] getClaimsFromUser(UserPrincipal userPrincipal) {
            List<String> authorities = new ArrayList<>();
            userPrincipal.getAuthorities().forEach(authority -> authorities.add(authority.getAuthority()));
            return authorities.toArray(new String[0]);
        }

        private String[] getClaimsFromToken(String token) {
            JWTVerifier jwtVerifier = getJwtVerifier();
            return jwtVerifier.verify(token).getClaim(AppConstants.AUTHORITIES).asArray(String.class);
        }

        private JWTVerifier getJwtVerifier() {
            JWTVerifier jwtVerifier;
            try {
                Algorithm algorithm = Algorithm.HMAC512(jwtSecret);
                jwtVerifier = JWT.require(algorithm).build();
            } catch (JWTVerificationException e) {
                throw new JWTVerificationException(AppConstants.TOKEN_UNVERIFIABLE);
            }
            return jwtVerifier;
        }
    }
}
