package fr.gherriy.relais.api.securite;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

import fr.gherriy.relais.api.cleapi.AuthentificationCleApiService;

@Configuration
public class SecuriteCleApiConfig {

    @Bean
    @Order(1)
    SecurityFilterChain chaineCleApi(HttpSecurity http, AuthentificationCleApiService authentificationCleApiService,
            PointEntreeCleApi pointEntreeCleApi) throws Exception {
        http
            .securityMatcher("/v1/**")
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
            .addFilterBefore(new FiltreCleApi(authentificationCleApiService), AuthorizationFilter.class)
            .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(pointEntreeCleApi));
        return http.build();
    }
}
