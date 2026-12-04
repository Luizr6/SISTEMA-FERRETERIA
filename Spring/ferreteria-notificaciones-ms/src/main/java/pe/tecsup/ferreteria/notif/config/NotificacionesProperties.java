package pe.tecsup.ferreteria.notif.config;

import java.time.ZoneId;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ferreteria")
public record NotificacionesProperties(
        Jwt jwt,
        Notificaciones notificaciones,
        Cors cors,
        String zonaHoraria,
        Negocio negocio,
        Mail mail
) {
    public ZoneId zona() {
        return ZoneId.of(zonaHoraria == null || zonaHoraria.isBlank() ? "America/Lima" : zonaHoraria);
    }

    public record Jwt(String secret) {}

    public record Notificaciones(String apiKey) {}

    public record Cors(List<String> origenes) {}

    public record Negocio(String nombre) {}

    public record Mail(
            String host,
            int port,
            String username,
            String password,
            String from,
            String adminDestino,
            boolean starttls
    ) {
        public boolean configurado() {
            return host != null && !host.isBlank()
                    && username != null && !username.isBlank()
                    && password != null && !password.isBlank();
        }
    }
}
