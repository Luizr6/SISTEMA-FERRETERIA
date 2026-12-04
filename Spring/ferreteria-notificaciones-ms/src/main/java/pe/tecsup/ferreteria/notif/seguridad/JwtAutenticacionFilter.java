package pe.tecsup.ferreteria.notif.seguridad;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import pe.tecsup.ferreteria.notif.config.NotificacionesProperties;

/**
 * Filtro de Spring Security: autentica con X-API-Key (llamadas internas de Django / Reportes)
 * o con Bearer JWT de Django SimpleJWT.
 */
public class JwtAutenticacionFilter extends OncePerRequestFilter {

    public static final String ATTR_ERROR_AUTH = "ferreteria.auth.error";

    private final JwtDjangoService jwt;
    private final String apiKey;

    public JwtAutenticacionFilter(JwtDjangoService jwt, NotificacionesProperties props) {
        this.jwt = jwt;
        this.apiKey = props.notificaciones().apiKey();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String path = req.getRequestURI();

        // Llamada interna servidor-a-servidor para despachar notificaciones
        if ("POST".equalsIgnoreCase(req.getMethod()) && "/api/notificaciones/eventos".equals(path)) {
            String keyHeader = req.getHeader("X-API-Key");
            if (keyHeader != null && apiKey != null && !apiKey.isBlank()
                    && MessageDigest.isEqual(apiKey.getBytes(StandardCharsets.UTF_8),
                            keyHeader.getBytes(StandardCharsets.UTF_8))) {
                UsuarioToken servicio = UsuarioToken.servicioInterno();
                var auth = new UsernamePasswordAuthenticationToken(
                        servicio, null, List.of(new SimpleGrantedAuthority("ROLE_SERVICIO")));
                SecurityContextHolder.getContext().setAuthentication(auth);
                chain.doFilter(req, res);
                return;
            }
        }

        String header = req.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                UsuarioToken u = jwt.validar(header.substring(7).trim());
                var auth = new UsernamePasswordAuthenticationToken(
                        u, null, List.of(new SimpleGrantedAuthority("ROLE_" + u.rol())));
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (JwtDjangoService.TokenInvalidoException e) {
                SecurityContextHolder.clearContext();
                req.setAttribute(ATTR_ERROR_AUTH, e.getMessage());
            }
        }

        chain.doFilter(req, res);
    }
}
