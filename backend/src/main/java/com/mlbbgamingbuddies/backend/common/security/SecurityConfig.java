package com.mlbbgamingbuddies.backend.common.security;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.mlbbgamingbuddies.backend.auth.AuthCookies;
import com.mlbbgamingbuddies.backend.auth.AuthProperties;
import com.mlbbgamingbuddies.backend.auth.GoogleOidcUserService;
import com.mlbbgamingbuddies.backend.auth.JwtCookieAuthenticationFilter;
import com.mlbbgamingbuddies.backend.auth.JwtService;
import com.mlbbgamingbuddies.backend.auth.OAuth2LoginFailureHandler;
import com.mlbbgamingbuddies.backend.auth.OAuth2LoginSuccessHandler;
import com.mlbbgamingbuddies.backend.user.UserRepository;

@Configuration
@EnableMethodSecurity
@EnableConfigurationProperties(AuthProperties.class)
public class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService, UserRepository users,
			AuthCookies cookies, GoogleOidcUserService oidcUserService, OAuth2LoginSuccessHandler successHandler,
			OAuth2LoginFailureHandler failureHandler, ProblemDetailAuthEntryPoint entryPoint,
			ProblemDetailAccessDeniedHandler accessDeniedHandler) throws Exception {
		http
				.cors(Customizer.withDefaults())
				// Cookie auth => CSRF protection on. SPA mode: XSRF-TOKEN cookie readable by JS, echoed in X-XSRF-TOKEN.
				.csrf(csrf -> csrf.spa())
				.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.exceptionHandling(e -> e.authenticationEntryPoint(entryPoint).accessDeniedHandler(accessDeniedHandler))
				.addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class)
				.addFilterBefore(new JwtCookieAuthenticationFilter(jwtService, users, cookies),
						UsernamePasswordAuthenticationFilter.class)
				.oauth2Login(o -> o
						.loginPage("/login")
						.userInfoEndpoint(u -> u.oidcUserService(oidcUserService))
						.successHandler(successHandler)
						.failureHandler(failureHandler))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(HttpMethod.GET, "/api/health", "/api/heroes", "/actuator/health", "/actuator/health/**").permitAll()
						// Public profile page; what it returns is filtered per viewer in PlayerProfileMapper.
						.requestMatchers(HttpMethod.GET, "/api/players/{id:\\d+}").permitAll()
						.requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
						.requestMatchers("/oauth2/**", "/login/oauth2/**", "/login").permitAll()
						.requestMatchers(HttpMethod.POST, "/api/auth/logout").permitAll()
						.anyRequest().authenticated());
		return http.build();
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.allowed-origins}") List<String> origins) {
		CorsConfiguration config = new CorsConfiguration();
		config.setAllowedOrigins(origins);
		config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		config.setAllowedHeaders(List.of("*"));
		config.setAllowCredentials(true);
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", config);
		return source;
	}

}
