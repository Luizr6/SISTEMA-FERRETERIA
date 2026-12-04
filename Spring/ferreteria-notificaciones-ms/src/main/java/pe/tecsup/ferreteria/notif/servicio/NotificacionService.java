package pe.tecsup.ferreteria.notif.servicio;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import pe.tecsup.ferreteria.notif.config.NotificacionesProperties;
import pe.tecsup.ferreteria.notif.dominio.Notificacion;
import pe.tecsup.ferreteria.notif.repositorio.NotificacionRepository;
import pe.tecsup.ferreteria.notif.servicio.SmtpCorreoService.ResultadoEnvio;
import pe.tecsup.ferreteria.notif.web.dto.NotificacionRequest;
import pe.tecsup.ferreteria.notif.web.dto.NotificacionResponse;
import pe.tecsup.ferreteria.notif.web.dto.ResumenNotificaciones;

@Service
public class NotificacionService {

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final NotificacionRepository repo;
    private final SmtpCorreoService smtp;
    private final NotificacionesProperties props;

    public NotificacionService(NotificacionRepository repo, SmtpCorreoService smtp, NotificacionesProperties props) {
        this.repo = repo;
        this.smtp = smtp;
        this.props = props;
    }

    public NotificacionResponse procesar(NotificacionRequest req) {
        String tipo = normalizar(req.tipo(), "ALERTA", 40);
        String nivel = normalizar(req.nivel(), "INFO", 12);
        String canal = normalizar(req.canal(), "EMAIL", 16);
        String origen = normalizar(req.origen(), "SISTEMA", 24);
        String destino = (req.destinatario() == null || req.destinatario().isBlank())
                ? smtp.destinatarioPorDefecto()
                : req.destinatario().trim();

        Notificacion n = new Notificacion(
                tipo, nivel, canal, origen, truncar(req.modulo(), 40),
                truncar(destino, 180), truncar(req.titulo().trim(), 180),
                req.mensaje().trim(), truncar(req.referenciaId(), 60));

        String asunto = "[" + nivel + "] " + n.getTitulo();
        String html = construirHtml(n);
        ResultadoEnvio res = smtp.enviar(destino, asunto, html);

        switch (res.estado()) {
            case "ENVIADO" -> n.marcarEnviado();
            case "SIMULADO" -> n.marcarSimulado(res.detalle());
            default -> n.marcarError(res.detalle());
        }
        return NotificacionResponse.de(repo.save(n));
    }

    public Page<NotificacionResponse> listar(String estado, String tipo, String nivel, int page, int size) {
        int tam = Math.min(Math.max(size, 1), 100);
        return repo.buscar(
                estado == null ? "" : estado.trim().toUpperCase(),
                tipo == null ? "" : tipo.trim().toUpperCase(),
                nivel == null ? "" : nivel.trim().toUpperCase(),
                PageRequest.of(Math.max(page, 0), tam))
                .map(NotificacionResponse::de);
    }

    public ResumenNotificaciones resumen(int dias) {
        int ventana = Math.min(Math.max(dias, 1), 90);
        Instant desde = Instant.now().minus(ventana, ChronoUnit.DAYS);
        Map<String, Long> porEstado = aMapa(repo.contarPorEstado(desde));
        Map<String, Long> porTipo = aMapa(repo.contarPorTipo(desde));
        long total = repo.countByFechaGreaterThanEqual(desde);
        return new ResumenNotificaciones(
                ventana, total,
                porEstado.getOrDefault("ENVIADO", 0L),
                porEstado.getOrDefault("SIMULADO", 0L),
                porEstado.getOrDefault("ERROR", 0L),
                smtp.smtpActivo() ? "SMTP" : "SIMULADO",
                smtp.destinatarioPorDefecto(),
                porTipo);
    }

    private String construirHtml(Notificacion n) {
        String negocio = props.negocio() != null && props.negocio().nombre() != null
                ? props.negocio().nombre() : "FERRETERÍA C&R";
        ZoneId zona = props.zona();
        String fecha = FECHA_HORA.format(n.getFecha().atZone(zona));
        String color = switch (n.getNivel()) {
            case "CRITICO" -> "#DC2626";
            case "ADVERTENCIA", "ALERTA" -> "#D97706";
            default -> "#2563EB";
        };
        String cuerpo = esc(n.getMensaje()).replace("\n", "<br/>");
        return """
                <div style="font-family:Arial,sans-serif;max-width:600px;margin:0 auto;border:1px solid #e5e7eb;border-radius:10px;overflow:hidden">
                  <div style="background:#0F1E3D;color:#ffffff;padding:16px 20px">
                    <div style="font-size:12px;opacity:.8">%s · Microservicio de Notificaciones</div>
                    <h2 style="margin:6px 0 0;font-size:18px">%s</h2>
                  </div>
                  <div style="padding:18px 20px;color:#1f2937;font-size:14px;line-height:1.5">
                    <span style="display:inline-block;padding:3px 10px;border-radius:999px;background:%s;color:#fff;font-size:11px;font-weight:bold">%s · %s</span>
                    <p style="margin:14px 0">%s</p>
                    <hr style="border:none;border-top:1px solid #e5e7eb;margin:16px 0"/>
                    <div style="font-size:12px;color:#6b7280">
                      Origen: <b>%s</b> · Fecha: %s%s
                    </div>
                  </div>
                </div>
                """.formatted(
                esc(negocio), esc(n.getTitulo()), color, esc(n.getNivel()), esc(n.getTipo()),
                cuerpo, esc(n.getOrigen()), fecha,
                n.getReferenciaId() != null && !n.getReferenciaId().isBlank()
                        ? " · Ref.: " + esc(n.getReferenciaId()) : "");
    }

    private static Map<String, Long> aMapa(List<Object[]> filas) {
        Map<String, Long> mapa = new LinkedHashMap<>();
        for (Object[] f : filas) {
            mapa.put(String.valueOf(f[0]), ((Number) f[1]).longValue());
        }
        return mapa;
    }

    private static String normalizar(String valor, String defecto, int max) {
        String s = (valor == null || valor.isBlank()) ? defecto : valor.trim().toUpperCase();
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static String truncar(String s, int max) {
        if (s == null || s.isBlank()) return null;
        String t = s.trim();
        return t.length() <= max ? t : t.substring(0, max);
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
