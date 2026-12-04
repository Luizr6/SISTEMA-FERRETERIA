package pe.tecsup.ferreteria.notif.seguridad;

import java.nio.charset.StandardCharsets;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import pe.tecsup.ferreteria.notif.config.NotificacionesProperties;

/**
 * Valida tokens JWT emitidos por Django SimpleJWT (firma HS256 con DJANGO_SECRET_KEY).
 */
@Service
public class JwtDjangoService {

    private final SecretKey clave;

    @Autowired
    public JwtDjangoService(NotificacionesProperties props) {
        this(props.jwt().secret());
    }

    public JwtDjangoService(String secreto) {
        if (secreto == null || secreto.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "ferreteria.jwt.secret debe tener al menos 32 caracteres (igual que DJANGO_SECRET_KEY).");
        }
        this.clave = new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    public UsuarioToken validar(String token) {
        try {
            Claims c = Jwts.parser()
                    .verifyWith(clave)
                    .clockSkewSeconds(30)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            if (!"access".equals(c.get("token_type", String.class))) {
                throw new TokenInvalidoException("Se esperaba un token de acceso.");
            }
            Object userId = c.get("user_id");
            if (userId == null) {
                throw new TokenInvalidoException("El token no contiene user_id.");
            }
            String rol = c.get("rol", String.class);
            return new UsuarioToken(
                    Long.valueOf(userId.toString()),
                    c.get("username", String.class),
                    rol == null ? "VENDEDOR" : rol,
                    false);
        } catch (TokenInvalidoException e) {
            throw e;
        } catch (JwtException | IllegalArgumentException e) {
            throw new TokenInvalidoException("Token inválido o expirado.");
        }
    }

    public static class TokenInvalidoException extends RuntimeException {
        public TokenInvalidoException(String mensaje) {
            super(mensaje);
        }
    }
}
