package pe.tecsup.ferreteria.notif.servicio;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import pe.tecsup.ferreteria.notif.config.NotificacionesProperties;

/**
 * Cliente SMTP estándar en Java 17 (STARTTLS en puerto 587 o SSL directo en 465).
 * Sin dependencias externas adicionales; si no hay credenciales configuradas, simula el envío.
 */
@Service
public class SmtpCorreoService {

    private static final Logger log = LoggerFactory.getLogger(SmtpCorreoService.class);
    private static final int TIMEOUT_MS = 10_000;

    private final NotificacionesProperties props;

    public SmtpCorreoService(NotificacionesProperties props) {
        this.props = props;
    }

    public boolean smtpActivo() {
        return props.mail() != null && props.mail().configurado();
    }

    public String destinatarioPorDefecto() {
        if (props.mail() == null) return "";
        if (props.mail().adminDestino() != null && !props.mail().adminDestino().isBlank()) {
            return props.mail().adminDestino().trim();
        }
        return props.mail().username() != null ? props.mail().username().trim() : "";
    }

    public ResultadoEnvio enviar(String destino, String asunto, String html) {
        String para = (destino == null || destino.isBlank()) ? destinatarioPorDefecto() : destino.trim();
        if (!smtpActivo()) {
            log.info("[Notificacion SIMULADA] -> {} | {}: {}", para.isBlank() ? "(sin destino)" : para, asunto,
                    html.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim());
            return ResultadoEnvio.simulado("Sin credenciales MAIL_USERNAME/MAIL_PASSWORD (modo simulado).");
        }
        if (para.isBlank()) {
            return ResultadoEnvio.error("No se especificó destinatario ni NOTIF_ADMIN_EMAIL.");
        }

        NotificacionesProperties.Mail mail = props.mail();
        String remitente = (mail.from() != null && !mail.from().isBlank()) ? mail.from().trim() : mail.username().trim();

        try {
            enviarPorSocket(mail, remitente, para, asunto, html);
            log.info("Correo enviado vía SMTP ({}) -> {}: {}", mail.host(), para, asunto);
            return ResultadoEnvio.enviado();
        } catch (Exception e) {
            log.warn("Error enviando correo SMTP a {}: {}", para, e.getMessage());
            return ResultadoEnvio.error(e.getMessage());
        }
    }

    private void enviarPorSocket(NotificacionesProperties.Mail mail, String from, String to,
                                 String asunto, String html) throws IOException {
        boolean sslDirecto = mail.port() == 465;
        Socket socket = sslDirecto
                ? SSLSocketFactory.getDefault().createSocket()
                : new Socket();
        socket.connect(new InetSocketAddress(mail.host(), mail.port()), TIMEOUT_MS);
        socket.setSoTimeout(TIMEOUT_MS);

        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
            BufferedWriter out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));

            esperar(in, 220);
            comando(in, out, "EHLO ferreteria.local", 250);

            if (!sslDirecto && mail.starttls()) {
                comando(in, out, "STARTTLS", 220);
                SSLSocket tls = (SSLSocket) ((SSLSocketFactory) SSLSocketFactory.getDefault())
                        .createSocket(socket, mail.host(), mail.port(), true);
                tls.startHandshake();
                socket = tls;
                in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
                out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
                comando(in, out, "EHLO ferreteria.local", 250);
            }

            comando(in, out, "AUTH LOGIN", 334);
            comando(in, out, b64(mail.username().trim()), 334);
            comando(in, out, b64(mail.password()), 235);

            comando(in, out, "MAIL FROM:<" + limpiarCorreo(from) + ">", 250);
            comando(in, out, "RCPT TO:<" + limpiarCorreo(to) + ">", 250, 251);
            comando(in, out, "DATA", 354);

            String nombreNegocio = props.negocio() != null && props.negocio().nombre() != null
                    ? props.negocio().nombre() : "Ferreteria C&R";
            StringBuilder msg = new StringBuilder();
            msg.append("From: ").append(codificarHeader(nombreNegocio)).append(" <").append(limpiarCorreo(from)).append(">\r\n");
            msg.append("To: <").append(limpiarCorreo(to)).append(">\r\n");
            msg.append("Subject: ").append(codificarHeader(asunto)).append("\r\n");
            msg.append("Message-ID: <").append(UUID.randomUUID()).append("@ferreteria.local>\r\n");
            msg.append("MIME-Version: 1.0\r\n");
            msg.append("Content-Type: text/html; charset=UTF-8\r\n");
            msg.append("Content-Transfer-Encoding: base64\r\n\r\n");

            String cuerpoB64 = Base64.getMimeEncoder(76, "\r\n".getBytes(StandardCharsets.US_ASCII))
                    .encodeToString(html.getBytes(StandardCharsets.UTF_8));
            msg.append(cuerpoB64).append("\r\n.\r\n");

            out.write(msg.toString());
            out.flush();
            esperar(in, 250);

            try {
                comando(in, out, "QUIT", 221);
            } catch (IOException ignored) {
                // Algunos servidores cierran el socket inmediatamente tras 250
            }
        } finally {
            socket.close();
        }
    }

    private static String b64(String s) {
        return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    private static String codificarHeader(String texto) {
        return "=?UTF-8?B?" + b64(texto) + "?=";
    }

    private static String limpiarCorreo(String correo) {
        return correo.replaceAll("[\\r\\n<>]", "").trim();
    }

    private static void comando(BufferedReader in, BufferedWriter out, String cmd, int... esperados) throws IOException {
        out.write(cmd + "\r\n");
        out.flush();
        esperar(in, esperados);
    }

    private static void esperar(BufferedReader in, int... esperados) throws IOException {
        String linea;
        int codigo = -1;
        StringBuilder resp = new StringBuilder();
        while ((linea = in.readLine()) != null) {
            resp.append(linea).append(' ');
            if (linea.length() >= 3 && Character.isDigit(linea.charAt(0))) {
                codigo = Integer.parseInt(linea.substring(0, 3));
                if (linea.length() == 3 || linea.charAt(3) == ' ') {
                    break;
                }
            }
        }
        for (int ok : esperados) {
            if (codigo == ok) return;
        }
        throw new IOException("SMTP respondió " + codigo + ": " + resp.toString().trim());
    }

    public record ResultadoEnvio(String estado, String detalle) {
        public static ResultadoEnvio enviado() { return new ResultadoEnvio("ENVIADO", null); }
        public static ResultadoEnvio simulado(String motivo) { return new ResultadoEnvio("SIMULADO", motivo); }
        public static ResultadoEnvio error(String detalle) { return new ResultadoEnvio("ERROR", detalle); }
    }
}
