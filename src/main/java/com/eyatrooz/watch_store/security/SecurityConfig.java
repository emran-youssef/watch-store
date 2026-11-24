package com.eyatrooz.watch_store.security;

import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.response.ErrorResponse;
import com.eyatrooz.watch_store.security.jwt.TokenService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.util.WebUtils;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.List;

// Decides who can call which endpoint, using the login token
@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final JsonMapper jsonMapper;

    @Bean
    // The rules every request goes through
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // Answers CORS checks before the token check, using the rules in CorsConfig
                .cors(Customizer.withDefaults())
                // Off: the SameSite=Lax cookie already blocks requests from other sites
                .csrf(csrf -> csrf.disable())
                // No server sessions; every request carries its own token
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // No Spring login page or browser login popup
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .authorizeHttpRequests(auth -> auth
                        // Public: no login needed
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/register/code", "/api/auth/login", "/api/auth/logout", "/api/auth/refresh").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/products/**").permitAll()
                        .requestMatchers("/api/guest/orders/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/recommendations").permitAll()
                        .requestMatchers("/api/health").permitAll()
                        // Spring's error page, so errors keep their real status instead of 401
                        .requestMatchers("/error").permitAll()
                        // Owner only
                        .requestMatchers("/api/admin/**").hasRole("OWNER")
                        // Everything else needs a login
                        .anyRequest().authenticated())
                // No token or wrong role: answer in our error shape
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(notLoggedIn())
                        .accessDeniedHandler(noAccess()))
                // Spring's built-in JWT check (not jjwt), using our JwtDecoder
                .oauth2ResourceServer(oauth -> oauth
                        .bearerTokenResolver(cookieTokenReader())
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(roleReader()))
                        // Expired or changed token: same answers
                        .authenticationEntryPoint(notLoggedIn())
                        .accessDeniedHandler(noAccess()));

        return http.build();
    }

    // 401: no login, or the token is expired or changed
    private AuthenticationEntryPoint notLoggedIn(){
        return (request, response, ex) ->
                writeError(request, response, ErrorType.UNAUTHENTICATED, "Please log in to continue");
    }

    // 403: logged in, but a customer called an owner endpoint
    private AccessDeniedHandler noAccess(){
        return (request, response, ex) ->
                writeError(request, response, ErrorType.FORBIDDEN, "You don't have access to this page");
    }

    // Writes the same error JSON as GlobalHandler; security errors never reach it
    private void writeError(HttpServletRequest request, HttpServletResponse response, ErrorType type, String message) throws IOException {
        var body = ErrorResponse.build(type, message, List.of(), request.getRequestURI());

        response.setStatus(type.getStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        jsonMapper.writeValue(response.getOutputStream(), body);
    }

    // Turns the token's role (OWNER) into a Spring role (ROLE_OWNER)
    private JwtAuthenticationConverter roleReader(){
        var roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("role");
        roles.setAuthorityPrefix("ROLE_");

        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return converter;
    }

    // Reads the login token from the cookie instead of the Authorization header
    private BearerTokenResolver cookieTokenReader(){
        return request -> {
            Cookie cookie = WebUtils.getCookie(request, TokenService.COOKIE_NAME);
            // No cookie (or an empty one) means not logged in
            if (cookie == null || cookie.getValue().isBlank())
                return null;
            return cookie.getValue();
        };
    }
}
