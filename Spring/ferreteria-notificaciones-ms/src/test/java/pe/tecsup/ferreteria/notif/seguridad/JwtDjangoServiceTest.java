package pe.tecsup.ferreteria.notif.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;

import io.jsonwebtoken.Jwts;

class JwtDjangoServiceTest {

    private static final String SECRETO = "dev-solo-local-cambiar-en-produccion-ferreteria-2026";
    private final JwtDjangoService servicio = new JwtDjangoService(SECRETO);

    @Test
    void validaTokenAccessDeDjango() {
        SecretKey key = new SecretKeySpec(SECRETO.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        String token = Jwts.builder()
                .claim("token_type", "access")
                .claim("user_id", "1")
                .claim("username", "demo_admin")
                .claim("rol", "ADMIN")
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(key)
                .compact();

        UsuarioToken u = servicio.validar(token);
        assertEquals(1L, u.id());
        assertEquals("demo_admin", u.username());
        assertTrue(u.esAdmin());
    }

    @Test
    void rechazaTokenRefresh() {
        SecretKey key = new SecretKeySpec(SECRETO.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        String token = Jwts.builder()
                .claim("token_type", "refresh")
                .claim("user_id", "1")
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(key)
                .compact();

        assertThrows(JwtDjangoService.TokenInvalidoException.class, () -> servicio.validar(token));
    }
}
