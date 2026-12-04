package pe.tecsup.ferreteria.ms.servicio;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Envío asíncrono y tolerante a fallos hacia ferreteria-notificaciones-ms (:8082).
 * Si el servicio de notificaciones está apagado o la URL vacía, nunca rompe el flujo principal.
 */
@Component
public class NotificacionesCliente {

    private static final Logger log = LoggerFactory.getLogger(NotificacionesCliente.class);

    private final String url;
    private final String apiKey;
    private final ObjectMapper json;
    private final HttpClient http;

    public NotificacionesCliente(
            @Value("${ferreteria.notificaciones.url:}") String url,
            @Value("${ferreteria.notificaciones.api-key:clave-servicio-dev-2026}") String apiKey,
            ObjectMapper json) {
        this.url = url == null ? "" : url.trim();
        this.apiKey = apiKey == null ? "" : apiKey;
        this.json = json;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    }

    public void enviar(String tipo, String nivel, String modulo, String titulo, String mensaje, String referenciaId) {
        if (url.isBlank()) {
            return;
        }
        try {
            Map<String, Object> cuerpo = new LinkedHashMap<>();
            cuerpo.put("tipo", tipo);
            cuerpo.put("nivel", nivel);
            cuerpo.put("canal", "EMAIL");
            cuerpo.put("origen", "REPORTES_MS");
            if (modulo != null) cuerpo.put("modulo", modulo);
            cuerpo.put("titulo", titulo);
            cuerpo.put("mensaje", mensaje);
            if (referenciaId != null) cuerpo.put("referencia_id", referenciaId);

            String payload = json.writeValueAsString(cuerpo);
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(4))
                    .header("Content-Type", "application/json")
                    .header("X-API-Key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build();

            http.sendAsync(req, HttpResponse.BodyHandlers.discarding())
                    .exceptionally(ex -> {
                        log.debug("No se pudo enviar notificación a {}: {}", url, ex.getMessage());
                        return null;
                    });
        } catch (Exception e) {
            log.debug("Error preparando notificación: {}", e.getMessage());
        }
    }
}
