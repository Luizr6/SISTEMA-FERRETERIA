package pe.tecsup.ferreteria.notif;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableAsync;

import pe.tecsup.ferreteria.notif.config.NotificacionesProperties;

@SpringBootApplication
@EnableAsync
@EnableConfigurationProperties(NotificacionesProperties.class)
public class FerreteriaNotificacionesApplication {

    public static void main(String[] args) {
        SpringApplication.run(FerreteriaNotificacionesApplication.class, args);
    }
}
