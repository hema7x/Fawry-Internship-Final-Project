package com.intern.team_activity_portal.Config;

import com.intern.team_activity_portal.Security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthFilter;
    private final CorsConfigurationSource corsConfigurationSource;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthFilter, CorsConfigurationSource corsConfigurationSource) {
        this.jwtAuthFilter = jwtAuthFilter;
        this.corsConfigurationSource = corsConfigurationSource;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/v3/api-docs/**",
                                "/v3/api-docs",
                                "/swagger-ui/**",
                                "/swagger-ui.html"
                        ).permitAll()
                        .requestMatchers("/auth/login").permitAll()
                        .requestMatchers("/auth/users/list").permitAll()
                        .requestMatchers("/ws/**").permitAll()
                        .requestMatchers("/notifications/**").authenticated()
                        .requestMatchers("/auth/me").authenticated()
                        .requestMatchers("/auth/register").hasAnyRole("TEAM_LEADER", "SUPER_ADMIN")

                        .requestMatchers(HttpMethod.GET, "/activitytype/viewall").hasAnyRole("DEVELOPER", "CHAPTER_LEADER", "TEAM_LEADER", "SUPER_ADMIN")
                        .requestMatchers("/activitytype/**").hasAnyRole("TEAM_LEADER", "SUPER_ADMIN")

                        .requestMatchers(HttpMethod.PATCH, "/user/changepassword/**").hasAnyRole("DEVELOPER", "CHAPTER_LEADER", "TEAM_LEADER", "SUPER_ADMIN")
                        .requestMatchers(HttpMethod.GET, "/user/viewall").hasAnyRole("CHAPTER_LEADER", "TEAM_LEADER", "SUPER_ADMIN")
                        .requestMatchers("/user/**").hasAnyRole("TEAM_LEADER", "SUPER_ADMIN")

                        .requestMatchers("/activity/add").hasAnyRole("DEVELOPER", "CHAPTER_LEADER", "TEAM_LEADER", "SUPER_ADMIN")
                        .requestMatchers("/activity/{id}/submit").hasAnyRole("DEVELOPER", "CHAPTER_LEADER", "TEAM_LEADER", "SUPER_ADMIN")
                        .requestMatchers("/activity/update/{id}").hasAnyRole("DEVELOPER", "CHAPTER_LEADER", "TEAM_LEADER", "SUPER_ADMIN")
                        .requestMatchers("/activity/delete/**").hasAnyRole("DEVELOPER", "CHAPTER_LEADER", "TEAM_LEADER", "SUPER_ADMIN")
                        .requestMatchers("/activity/developer/{developerId}").hasAnyRole("DEVELOPER", "CHAPTER_LEADER", "TEAM_LEADER", "SUPER_ADMIN")
                        .requestMatchers("/activity/squad/{squadId}").hasAnyRole("CHAPTER_LEADER", "TEAM_LEADER", "SUPER_ADMIN")
                        .requestMatchers("/activity/pendingreviews").hasAnyRole("TEAM_LEADER", "CHAPTER_LEADER", "SUPER_ADMIN")
                        .requestMatchers("/activity/viewall").hasAnyRole("DEVELOPER", "CHAPTER_LEADER", "TEAM_LEADER", "SUPER_ADMIN")

                        .requestMatchers("/dashboard/developer/**").hasRole("DEVELOPER")
                        .requestMatchers("/dashboard/chapter-leader/**").hasRole("CHAPTER_LEADER")
                        .requestMatchers("/dashboard/team-leader/**").hasAnyRole("TEAM_LEADER", "SUPER_ADMIN")

                        .requestMatchers("/report/viewAllTeamsReport/**").hasAnyRole("TEAM_LEADER", "SUPER_ADMIN")
                        .requestMatchers("/report/viewChapterLeadReport/**").hasRole("CHAPTER_LEADER")
                        .requestMatchers("/report/viewUserReport/**").hasAnyRole("DEVELOPER", "TEAM_LEADER", "CHAPTER_LEADER", "SUPER_ADMIN")
                        .requestMatchers("/report/viewTeamReport/**").hasAnyRole("TEAM_LEADER", "CHAPTER_LEADER", "SUPER_ADMIN")
                        .requestMatchers("/report/**").hasAnyRole("TEAM_LEADER", "CHAPTER_LEADER", "SUPER_ADMIN")

                        .requestMatchers("/review/viewReviewByActivity/**").hasAnyRole("DEVELOPER", "TEAM_LEADER", "CHAPTER_LEADER", "SUPER_ADMIN")
                        .requestMatchers("/review/**").hasAnyRole("TEAM_LEADER", "CHAPTER_LEADER", "SUPER_ADMIN")

                        .requestMatchers(HttpMethod.GET, "/squad/viewAll").hasAnyRole("CHAPTER_LEADER", "TEAM_LEADER", "SUPER_ADMIN")
                        .requestMatchers("/squad/**").hasAnyRole("TEAM_LEADER", "SUPER_ADMIN")

                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}