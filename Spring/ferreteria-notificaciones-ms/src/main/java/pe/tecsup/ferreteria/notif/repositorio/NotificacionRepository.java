package pe.tecsup.ferreteria.notif.repositorio;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import pe.tecsup.ferreteria.notif.dominio.Notificacion;

public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {

    @Query("""
            select n from Notificacion n
            where (:estado = '' or n.estado = :estado)
              and (:tipo = '' or n.tipo = :tipo)
              and (:nivel = '' or n.nivel = :nivel)
            order by n.fecha desc, n.id desc
            """)
    Page<Notificacion> buscar(@Param("estado") String estado, @Param("tipo") String tipo,
                              @Param("nivel") String nivel, Pageable pageable);

    @Query("select n.estado, count(n) from Notificacion n where n.fecha >= :desde group by n.estado")
    List<Object[]> contarPorEstado(@Param("desde") Instant desde);

    @Query("select n.tipo, count(n) from Notificacion n where n.fecha >= :desde group by n.tipo")
    List<Object[]> contarPorTipo(@Param("desde") Instant desde);

    long countByFechaGreaterThanEqual(Instant desde);
}
