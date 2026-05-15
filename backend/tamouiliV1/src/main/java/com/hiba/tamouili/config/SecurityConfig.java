package com.hiba.tamouili.config;

import com.hiba.tamouili.security.CustomUserDetailsService;
import com.hiba.tamouili.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * Configuration de sécurité pour Tamouili avec JWT
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {
    
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final CustomUserDetailsService customUserDetailsService;
    
    /**
     * Encodeur de mot de passe BCrypt
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
    
    /**
     * Authentication Provider - Configures BCrypt password matching
     * This ensures passwordEncoder.matches() is used for password verification
     */
    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(customUserDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }
    
    /**
     * Configuration du gestionnaire d'authentification
     * Explicitly wires DaoAuthenticationProvider to AuthenticationManager
     */
    @Bean
    public AuthenticationManager authenticationManager(HttpSecurity http) throws Exception {
        AuthenticationManagerBuilder authBuilder = http.getSharedObject(AuthenticationManagerBuilder.class);
        authBuilder.authenticationProvider(authenticationProvider());
        return authBuilder.build();
    }
    
    /**
     * Configuration des règles de sécurité HTTP
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // Désactiver CSRF pour une API REST
            .csrf(csrf -> csrf.disable())
            
            // Configuration CORS
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            
            // Configuration des autorisations
            .authorizeHttpRequests(auth -> auth
                // Routes publiques - OTP et inscription
                .requestMatchers("/api/otp/**").permitAll()
                .requestMatchers("/api/client/register", "/api/client/check-email").permitAll()
                
                // Route de connexion publique clients/employés
                .requestMatchers("/api/auth/**").permitAll()
                
                // Admin login - MUST be declared BEFORE the /api/admin/** rule
                .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/admin/login").permitAll()
                
                // Client profile — authenticated clients only
                .requestMatchers("/api/client/profile").authenticated()
                
                // Client final simulation actions (authenticated via JWT, no role restriction needed here)
                .requestMatchers("/api/client/demandes/*/final-simulation").authenticated()
                .requestMatchers("/api/client/demandes/*/confirmer").authenticated()
                .requestMatchers("/api/client/demandes/*/annuler").authenticated()                
                // Simulation publique (avant authentification)
                .requestMatchers("/api/demandes/simulate").permitAll()
                
                // Documents requis - accessible pour simulation (avant et après auth)
                .requestMatchers("/api/documents/type-documents/required").permitAll()
                
                // Swagger/OpenAPI docs
                .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
                
                // Actuator endpoints
                .requestMatchers("/actuator/**").permitAll()
                
                // Admin routes - require ROLE_ADMIN
                // /api/admin/login is already matched above so it won't reach here
                .requestMatchers("/api/admin/**").hasRole("ADMIN")

                // Employe routes - accessible à tout utilisateur authentifié avec un rôle employe.
                // La granularité fine est gérée par @PreAuthorize sur chaque controller.
                // On utilise authenticated() pour éviter tout conflit entre le préfixe ROLE_
                // et les valeurs stockées en base (EMPLOYEE, ADMIN, MANAGER).
                .requestMatchers("/api/employe/**").authenticated()

                // Client financement routes
                .requestMatchers("/api/client/financements/**").hasRole("CLIENT")
                
                // Toutes les autres routes API - nécessitent authentification
                .requestMatchers("/api/**").authenticated()
                
                // Tout le reste - nécessite authentification
                .anyRequest().authenticated()
            )
            
            // Politique de session stateless (pour JWT)
            .sessionManagement(session -> 
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            
            // Désactiver login par défaut
            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable())

            // Réponses JSON pour 401 et 403 — évite les réponses vides qui cassent response.json()
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, authException) -> {
                    response.setStatus(401);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.getWriter().write(
                        "{\"success\":false,\"message\":\"Non authentifié: " + authException.getMessage() + "\"}");
                })
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    response.setStatus(403);
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.getWriter().write(
                        "{\"success\":false,\"message\":\"Accès refusé: " + accessDeniedException.getMessage() + "\"}");
                })
            )
            
            // Ajouter le filtre JWT avant UsernamePasswordAuthenticationFilter
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        
        return http.build();
    }
    
    /**
     * Configuration CORS - MUST be properly configured for Spring Security
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        
        // Use allowedOriginPatterns for dynamic origins with credentials
        configuration.setAllowedOriginPatterns(List.of(
            "http://localhost:3000",
            "http://localhost:3001",
            "http://localhost:3002",
            "http://localhost:4200",
            "http://localhost:8080"
        ));
        
        // Allow all standard HTTP methods including OPTIONS for preflight
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        
        // Allow all headers that browsers might send
        configuration.setAllowedHeaders(Arrays.asList(
            "Authorization",
            "Content-Type",
            "X-Requested-With",
            "Accept",
            "Origin",
            "Access-Control-Request-Method",
            "Access-Control-Request-Headers",
            "Cache-Control",
            "Pragma"
        ));
        
        // Expose headers to frontend
        configuration.setExposedHeaders(Arrays.asList(
            "Access-Control-Allow-Origin",
            "Access-Control-Allow-Credentials",
            "Authorization"
        ));
        
        // Allow credentials (cookies, authorization headers)
        configuration.setAllowCredentials(true);
        
        // Cache preflight response for 1 hour
        configuration.setMaxAge(3600L);
        
        // Apply CORS configuration to ALL paths
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        
        return source;
    }
}
