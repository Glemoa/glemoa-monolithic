package hyunsub.glemoa.global.config;

import hyunsub.glemoa.global.filter.JwtAuthFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/glemoa-member/member/doSave", "/glemoa-member/member/doLogin",
                                "/glemoa-member/member/google/doLogin", "/glemoa-member/member/kakao/doLogin",
                                "/glemoa-member/member/refreshToken",
                                "/glemoa-reader/recent-posts", "/glemoa-reader/today-recommended-posts",
                                "/glemoa-reader/today-view-count-posts", "/glemoa-reader/search-posts",
                                "/glemoa-reader/search-today-recommended-posts", "/glemoa-reader/search-today-view-count-posts",
                                "/glemoa-reader/post/**",
                                "/glemoa-view-count-rank/ranks/daily", "/glemoa-view-count-rank/views/**"
                        ).permitAll()
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
