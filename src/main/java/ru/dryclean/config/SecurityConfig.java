package ru.dryclean.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Настройка безопасности: форма входа, разграничение доступа по ролям, BCrypt, CSRF.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * Кодировщик паролей BCrypt: в базе хранятся только хэши.
     *
     * @return кодировщик
     */
    @Bean
    public static PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Цепочка фильтров безопасности. Неавторизованному пользователю доступны только вход, регистрация и статические ресурсы.
     * Защита от CSRF включена по умолчанию; XSS предотвращается экранированием в Thymeleaf.
     *
     * @param http настройка безопасности
     * @return цепочка фильтров
     * @throws Exception при ошибке конфигурации
     */
    @Bean

    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/login", "/register", "/forgot-password", "/forgot-password/**", "/error", "/error/**",
                                "/css/**", "/js/**", "/img/**", "/favicon.ico").permitAll()
                        .requestMatchers("/admin/**", "/stats", "/api/stats").hasRole("ADMIN")
                        .requestMatchers("/manager/**").hasAnyRole("MANAGER", "ADMIN")
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .defaultSuccessUrl("/", true)
                        .failureUrl("/login?error")
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll());
        return http.build();
    }
}
