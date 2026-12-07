package com.example.BarberiaLaClasica.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import com.example.BarberiaLaClasica.service.UserDetailsServiceImpl;

import jakarta.servlet.http.HttpSession;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final Logger logger = LoggerFactory.getLogger(SecurityConfig.class);

    @Autowired
    private UserDetailsServiceImpl userDetailsService;

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf
                        .ignoringRequestMatchers(
                                "/secretario/recepcion/api-consumos/**",
                                "/api/clientes/**"))
                .userDetailsService(userDetailsService)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health").permitAll()
                        .requestMatchers("/actuator/**").hasRole("ADMINISTRADOR")

                        .requestMatchers(
                                "/", "/cliente/login", "/cliente/registro", "/reservar",
                                "/api/citas/horas-disponibles",
                                "/api/citas/pre-reserva",
                                "/api/clientes/consulta-dni/**", "/acceso-denegado",
                                "/css/**", "/js/**", "/images/**", "/uploads/**")
                        .permitAll()

                        .requestMatchers("/api/clientes/**").hasAnyRole("ADMINISTRADOR", "SECRETARIO")

                        .requestMatchers("/admin/clientes/**", "/admin/clientes")
                        .hasAnyRole("ADMINISTRADOR", "SECRETARIO")

                        .requestMatchers("/admin/productos/compras/**").hasAnyRole("ADMINISTRADOR", "SECRETARIO")
                        .requestMatchers("/admin/productos").hasAnyRole("ADMINISTRADOR", "SECRETARIO")

                        .requestMatchers("/secretario/citas/**").hasAuthority("GESTION_CITAS")
                        .requestMatchers("/secretario/pedidos/**").hasAuthority("GESTION_PEDIDOS")
                        .requestMatchers("/secretario/recepcion/notas-venta/**").hasAuthority("GESTION_NOTAS_VENTA")
                        .requestMatchers("/secretario/recepcion/**").hasAuthority("GESTION_RECEPCION")
                        .requestMatchers("/secretario/cliente/**").hasAuthority("GESTION_CLIENTES")
                        .requestMatchers("/secretario/dashboard").hasAnyRole("SECRETARIO", "ADMINISTRADOR")

                        .requestMatchers("/cliente/dashboard/**", "/cliente/perfil/**").hasRole("CLIENTE")
                        .requestMatchers("/cliente/carrito/**", "/cliente/mis-pedidos").hasRole("CLIENTE")
                        .requestMatchers("/api/carrito/**").permitAll()
                        .requestMatchers("/api/auth/check").permitAll()

                        .requestMatchers("/admin/**").hasRole("ADMINISTRADOR")

                        .anyRequest().authenticated())

                .formLogin(form -> form
                        .loginPage("/cliente/login")
                        .loginProcessingUrl("/cliente/login")
                        .successHandler((request, response, authentication) -> {
                            String role = authentication.getAuthorities().stream()
                                    .map(a -> a.getAuthority())
                                    .filter(a -> a.startsWith("ROLE_"))
                                    .findFirst().orElse("");

                            logger.info("Usuario autenticado: {} con rol {}", authentication.getName(), role);

                            if (role.equals("ROLE_ADMINISTRADOR")) {
                                response.sendRedirect("/admin/dashboard");
                            } else if (role.equals("ROLE_SECRETARIO")) {
                                response.sendRedirect("/secretario/dashboard");
                            } else if (role.equals("ROLE_CLIENTE")) {
                                HttpSession session = request.getSession(false);
                                Object preCita = session != null ? session.getAttribute("preCita_servicioId") : null;
                                if (preCita != null) {
                                    response.sendRedirect("/cliente/reserva/pago");
                                } else {
                                    response.sendRedirect("/");
                                }
                            } else {
                                response.sendRedirect("/");
                            }
                        })
                        .failureHandler((request, response, exception) -> {
                            logger.warn("Intento de login fallido para el usuario: {}", request.getParameter("username"));
                            response.sendRedirect("/cliente/login?error");
                        })
                        .permitAll())

                .exceptionHandling(ex -> ex
                        .accessDeniedPage("/cliente/login?accesoDenegado"))

                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/cliente/login?logout")
                        .permitAll());

        return http.build();
    }
}