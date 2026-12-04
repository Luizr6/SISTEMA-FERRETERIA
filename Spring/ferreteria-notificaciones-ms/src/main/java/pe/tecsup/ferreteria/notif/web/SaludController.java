package pe.tecsup.ferreteria.notif.web;

import java.util.LinkedHashMap;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import pe.tecsup.ferreteria.notif.servicio.SmtpCorreoService;

@RestController
@RequestMapping("/api")
public class SaludController {

    private final DataSource dataSource;
    private final SmtpCorreoService smtp;

    public SaludController(DataSource dataSource, SmtpCorreoService smtp) {
        this.dataSource = dataSource;
        this.smtp = smtp;
    }

    @GetMapping("/salud")
    public Map<String, Object> salud() {
        String db = "OK";
        try (var conn = dataSource.getConnection(); var st = conn.createStatement()) {
            st.execute("SELECT 1");
        } catch (Exception e) {
            db = "ERROR";
        }
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("servicio", "ferreteria-notificaciones-ms");
        res.put("estado", "OK");
        res.put("base_datos", db);
        res.put("modo_correo", smtp.smtpActivo() ? "SMTP" : "SIMULADO");
        res.put("destinatario_configurado", !smtp.destinatarioPorDefecto().isBlank());
        return res;
    }
}
