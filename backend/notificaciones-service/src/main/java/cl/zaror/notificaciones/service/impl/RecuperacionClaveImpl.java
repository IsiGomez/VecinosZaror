package cl.zaror.notificaciones.service.impl;

import cl.zaror.notificaciones.dto.remote.UsuarioContactoRemotoDto;
import cl.zaror.notificaciones.exception.ApiException;
import cl.zaror.notificaciones.integration.UsuariosIntegracion;
import cl.zaror.notificaciones.model.Notificacion;
import cl.zaror.notificaciones.model.TipoNotificacion;
import cl.zaror.notificaciones.repository.NotificacionRepository;
import cl.zaror.notificaciones.security.Permisos;
import cl.zaror.notificaciones.service.RecuperacionClaveService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecuperacionClaveImpl implements RecuperacionClaveService {

    static final String TITULO = "Solicitud de nueva contraseña";

    static final long VENTANA_ANTI_REPETICION_MS = 10 * 60 * 1000L;

    private final UsuariosIntegracion usuarios;

    private final NotificacionRepository notificacionRepository;

    @Override
    public void solicitar(String email) {
        try {
            procesar(email.trim());
        } catch (ApiException e) {
            log.warn("No se pudo procesar la solicitud de nueva contraseña: {}", e.getMessage());
        }
    }

    private void procesar(String email) {
        Optional<UsuarioContactoRemotoDto> encontrado = usuarios.buscarPorEmail(email);
        if (encontrado.isEmpty() || !Boolean.TRUE.equals(encontrado.get().getActivo())) {
            return;
        }
        UsuarioContactoRemotoDto usuario = encontrado.get();

        List<Long> administradores = usuarios.idsConPermiso(Permisos.USUARIO_GESTIONAR).stream()
                .filter(id -> !id.equals(usuario.getId()))
                .toList();
        if (administradores.isEmpty()) {
            return;
        }

        String mensaje = usuario.getNombre() + " " + usuario.getApellido() + " (" + usuario.getEmail()
                + ") pidió una contraseña nueva. Asígnale una desde Gestión → Usuarios.";
        long ahora = System.currentTimeMillis();
        long desde = ahora - VENTANA_ANTI_REPETICION_MS;

        List<Notificacion> avisos = administradores.stream()
                .filter(adminId -> !notificacionRepository
                        .existsByUsuarioIdAndTituloAndMensajeAndFechaCreacionGreaterThan(adminId, TITULO, mensaje, desde))
                .map(adminId -> {
                    Notificacion n = new Notificacion();
                    n.setUsuarioId(adminId);
                    n.setTipo(TipoNotificacion.GENERAL);
                    n.setTitulo(TITULO);
                    n.setMensaje(mensaje);
                    n.setLeida(false);
                    n.setFechaCreacion(ahora);
                    return n;
                })
                .toList();

        if (!avisos.isEmpty()) {
            notificacionRepository.saveAll(avisos);
        }
    }

}
