package pe.tecsup.ferreteria.notif.seguridad;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpServletResponse;
import pe.tecsup.ferreteria.notif.config.NotificacionesProperties;

@Configuration
@EnableMethodSecurity
public class SeguridadConfig {

    private final NotificacionesProperties props;
    private final JwtDjangoService jwt;
    private final ObjectMapper mapper;

    public SeguridadConfig(NotificacionesProperties props, JwtDjangoService jwt, ObjectMapper mapper) {
        this.props = props;
        this.jwt = jwt;
        this.mapper = mapper;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(c -> c.configurationSource(corsSource()))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/salud", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**")
                                .permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/notificaciones/eventos")
                                .hasAnyRole("SERVICIO", "ADMIN")
                        .requestMatchers("/api/notificaciones/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, e) -> {
                            Object custom = req.getAttribute(JwtAutenticacionFilter.ATTR_ERROR_AUTH);
                            String msg = custom != null ? custom.toString() : "No autenticado. Envía Authorization: Bearer <token>.";
                            escribirError(res, HttpServletResponse.SC_UNAUTHORIZED, msg);
                        })
                        .accessDeniedHandler((req, res, e) ->
                                escribirError(res, HttpServletResponse.SC_FORBIDDEN, "Solo el Administrador puede consultar o probar notificaciones.")))
                .addFilterBefore(new JwtAutenticacionFilter(jwt, props), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsSource() {
        CorsConfiguration cfg = new CorsConfiguration();
        List<String> origenes = props.cors() != null && props.cors().origenes() != null
                ? props.cors().origenes()
                : List.of("http://localhost:5173", "http://127.0.0.1:5173");
        cfg.setAllowedOrigins(origenes);
        cfg.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
        cfg.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-API-Key"));
        cfg.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cfg);
        return source;
    }

    private void escribirError(HttpServletResponse res, int codigo, String mensaje) throws IOException {
        res.setStatus(codigo);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("codigo", codigo);
        body.put("mensaje", mensaje);
        body.put("detalle", Map.of("detail", mensaje));
        mapper.writeValue(res.getWriter(), body);
    }
}
