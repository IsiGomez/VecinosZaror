package cl.zaror.notificaciones.service.impl;

import cl.zaror.notificaciones.dto.request.AvisoRequestDto;
import cl.zaror.notificaciones.dto.request.NotificacionInternaRequestDto;
import cl.zaror.notificaciones.dto.response.AvisoEnviadoDto;
import cl.zaror.notificaciones.dto.response.NotificacionResponseDto;
import cl.zaror.notificaciones.exception.ApiException;
import cl.zaror.notificaciones.integration.UsuariosIntegracion;
import cl.zaror.notificaciones.mapper.NotificacionMapper;
import cl.zaror.notificaciones.model.Notificacion;
import cl.zaror.notificaciones.model.TipoNotificacion;
import cl.zaror.notificaciones.repository.NotificacionRepository;
import cl.zaror.notificaciones.security.UsuarioActual;
import cl.zaror.notificaciones.service.NotificacionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificacionImpl implements NotificacionService {

    private static final int MAXIMO_EN_BANDEJA = 200;

    private final NotificacionRepository notificacionRepository;

    private final UsuariosIntegracion usuarios;

    private final NotificacionMapper notificacionMapper;

    @Override
    @Transactional(readOnly = true)
    public List<NotificacionResponseDto> listarMias(UsuarioActual actual) {
        PageRequest pagina = PageRequest.of(0, MAXIMO_EN_BANDEJA, Sort.by(Sort.Direction.DESC, "fechaCreacion"));
        return notificacionMapper.toDtoList(notificacionRepository.findByUsuarioId(actual.id(), pagina));
    }

    @Override
    @Transactional(readOnly = true)
    public long contarNoLeidas(UsuarioActual actual) {
        return notificacionRepository.countByUsuarioIdAndLeidaFalse(actual.id());
    }

    @Override
    @Transactional
    public void marcarLeida(UsuarioActual actual, Long id) {
        Notificacion notificacion = notificacionRepository.findByIdAndUsuarioId(id, actual.id())
                .orElseThrow(() -> ApiException.noEncontrado("No existe el aviso con id " + id));
        notificacion.setLeida(true);
        notificacionRepository.save(notificacion);
    }

    @Override
    @Transactional
    public int marcarTodasLeidas(UsuarioActual actual) {
        return notificacionRepository.marcarTodasLeidas(actual.id());
    }

    @Override
    public AvisoEnviadoDto enviarAviso(UsuarioActual actual, AvisoRequestDto dto) {
        List<Long> destinatarios = usuarios.idsPorRoles(dto.getDestinatario().getRoles()).stream()
                .filter(id -> !id.equals(actual.id()))
                .distinct()
                .toList();
        if (destinatarios.isEmpty()) {
            throw ApiException.reglaDeNegocio("No hay usuarios activos que reciban este aviso.");
        }

        int enviados = crearVarios(destinatarios, TipoNotificacion.GENERAL,
                dto.getTitulo().trim(), dto.getMensaje().trim(), null);
        return new AvisoEnviadoDto(enviados);
    }

    @Override
    public int crear(NotificacionInternaRequestDto dto) {
        return crearVarios(dto.getUsuarioIds().stream().distinct().toList(), dto.getTipo(),
                dto.getTitulo().trim(), dto.getMensaje().trim(), dto.getReservaId());
    }

    private int crearVarios(List<Long> usuarioIds, TipoNotificacion tipo, String titulo, String mensaje, Long reservaId) {
        long ahora = System.currentTimeMillis();
        List<Notificacion> avisos = usuarioIds.stream().map(usuarioId -> {
            Notificacion n = new Notificacion();
            n.setUsuarioId(usuarioId);
            n.setTipo(tipo);
            n.setTitulo(titulo);
            n.setMensaje(mensaje);
            n.setReservaId(reservaId);
            n.setLeida(false);
            n.setFechaCreacion(ahora);
            return n;
        }).toList();

        notificacionRepository.saveAll(avisos);
        return avisos.size();
    }

}
