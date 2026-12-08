package cl.zaror.reservas.service.impl;

import cl.zaror.reservas.client.RecintosClient;
import cl.zaror.reservas.client.UsuariosClient;
import cl.zaror.reservas.dto.remote.RecintoRemotoDto;
import cl.zaror.reservas.dto.remote.UsuarioResumenRemotoDto;
import cl.zaror.reservas.dto.request.ReservaSolicitudRequestDto;
import cl.zaror.reservas.dto.response.ReservaInternaDto;
import cl.zaror.reservas.dto.response.ReservaResponseDto;
import cl.zaror.reservas.exception.ApiException;
import cl.zaror.reservas.integration.FinanzasIntegracion;
import cl.zaror.reservas.integration.NotificacionesIntegracion;
import cl.zaror.reservas.mapper.ReservaMapper;
import cl.zaror.reservas.model.EstadoReserva;
import cl.zaror.reservas.model.Reserva;
import cl.zaror.reservas.repository.ReservaRepository;
import cl.zaror.reservas.security.Permisos;
import cl.zaror.reservas.security.UsuarioActual;
import cl.zaror.reservas.service.ReservaService;
import feign.FeignException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ReservaImpl implements ReservaService {

    private static final List<EstadoReserva> ESTADOS_QUE_OCUPAN =
            List.of(EstadoReserva.PENDIENTE, EstadoReserva.CONFIRMADA);

    private static final Sort MAS_RECIENTES_PRIMERO = Sort.by(Sort.Direction.DESC, "fechaHoraInicio");

    private final ReservaRepository reservaRepository;

    private final RecintosClient recintosClient;

    private final UsuariosClient usuariosClient;

    private final FinanzasIntegracion finanzas;

    private final NotificacionesIntegracion notificaciones;

    private final ReservaMapper reservaMapper;

    private final TransactionTemplate transaccion;

    /** SERIALIZABLE para que dos solicitudes no puedan tomar el mismo horario a la vez. */
    private final TransactionTemplate transaccionSerializable;

    public ReservaImpl(ReservaRepository reservaRepository,
                       RecintosClient recintosClient,
                       UsuariosClient usuariosClient,
                       FinanzasIntegracion finanzas,
                       NotificacionesIntegracion notificaciones,
                       ReservaMapper reservaMapper,
                       PlatformTransactionManager transactionManager) {
        this.reservaRepository = reservaRepository;
        this.recintosClient = recintosClient;
        this.usuariosClient = usuariosClient;
        this.finanzas = finanzas;
        this.notificaciones = notificaciones;
        this.reservaMapper = reservaMapper;
        this.transaccion = new TransactionTemplate(transactionManager);
        this.transaccionSerializable = new TransactionTemplate(transactionManager);
        this.transaccionSerializable.setIsolationLevel(TransactionDefinition.ISOLATION_SERIALIZABLE);
    }


    @Override
    public ReservaResponseDto solicitar(UsuarioActual actual, ReservaSolicitudRequestDto dto) {
        long inicio = dto.getFechaHoraInicio();
        long fin = dto.getFechaHoraFin();
        if (fin <= inicio) {
            throw ApiException.solicitudInvalida("La hora de término debe ser posterior a la de inicio");
        }

        RecintoRemotoDto recinto = buscarRecintoActivo(dto.getRecintoId());
        if (dto.getNumeroAsistentes() > recinto.getCapacidadPersonas()) {
            throw ApiException.reglaDeNegocio(
                    "El recinto admite como máximo " + recinto.getCapacidadPersonas() + " personas");
        }

        Reserva nueva = new Reserva();
        nueva.setUsuarioId(actual.id());
        nueva.setRecintoId(dto.getRecintoId());
        nueva.setFechaHoraInicio(inicio);
        nueva.setFechaHoraFin(fin);
        nueva.setMotivo(dto.getMotivo().trim());
        nueva.setNumeroAsistentes(dto.getNumeroAsistentes());
        nueva.setEstado(EstadoReserva.PENDIENTE);
        nueva.setMontoTotal(recinto.getTarifaBase());
        nueva.setFechaSolicitud(System.currentTimeMillis());

        Reserva guardada = transaccionSerializable.execute(status -> {
            if (reservaRepository.contarSolapadas(nueva.getRecintoId(), ESTADOS_QUE_OCUPAN, inicio, fin) > 0) {
                throw ApiException.conflicto("El horario ya está ocupado");
            }
            return reservaRepository.save(nueva);
        });

        return detalle(guardada);
    }

    // Consultas

    @Override
    public List<ReservaResponseDto> listarTodas() {
        return enriquecer(reservaRepository.findAll(MAS_RECIENTES_PRIMERO));
    }

    @Override
    public List<ReservaResponseDto> listarDeUsuario(Long usuarioId) {
        return enriquecer(reservaRepository.findByUsuarioId(usuarioId, MAS_RECIENTES_PRIMERO));
    }

    @Override
    public ReservaResponseDto obtener(UsuarioActual actual, Long id) {
        Reserva reserva = buscar(id);
        boolean puedeVerla = actual.tienePermiso(Permisos.RESERVA_VER_TODAS)
                || (actual.esElMismo(reserva.getUsuarioId()) && actual.tienePermiso(Permisos.RESERVA_VER_PROPIAS));
        if (!puedeVerla) {
            throw ApiException.accesoDenegado("No puedes ver esta reserva");
        }
        return detalle(reserva);
    }

    @Override
    public List<ReservaResponseDto> ocupacion(Long recintoId, Long desde, Long hasta) {
        if (hasta <= desde) {
            throw ApiException.solicitudInvalida("El rango de fechas no es válido");
        }
        return enriquecer(reservaRepository.buscarOcupacion(recintoId, ESTADOS_QUE_OCUPAN, desde, hasta));
    }

    @Override
    public ReservaInternaDto obtenerInterna(Long id) {
        return reservaMapper.toInternaDto(buscar(id));
    }

    @Override
    public List<ReservaInternaDto> obtenerInternas(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return reservaMapper.toInternaDtoList(reservaRepository.findAllById(ids));
    }

    // confirmar / rechazar / cancelar

    @Override
    public ReservaResponseDto confirmar(UsuarioActual actual, Long id, String observacion) {
        return responder(actual, id, true, observacion);
    }

    @Override
    public ReservaResponseDto rechazar(UsuarioActual actual, Long id, String observacion) {
        return responder(actual, id, false, observacion);
    }

    private ReservaResponseDto responder(UsuarioActual actual, Long id, boolean aceptar, String observacion) {
        String obs = limpiar(observacion);

        Reserva reserva = transaccion.execute(status -> {
            Reserva r = buscar(id);
            if (r.getEstado() != EstadoReserva.PENDIENTE) {
                throw ApiException.conflicto("La reserva ya fue gestionada");
            }
            r.setEstado(aceptar ? EstadoReserva.CONFIRMADA : EstadoReserva.RECHAZADA);
            r.setGestionadaPorId(actual.id());
            r.setObservacion(obs);
            Reserva guardada = reservaRepository.save(r);
            if (!aceptar) {
                finanzas.devolverPagos(guardada.getId(), guardada.getUsuarioId(), "rechazada");
            }
            return guardada;
        });

        notificaciones.avisarAlVecino(
                reserva.getUsuarioId(),
                aceptar ? "RESERVA_CONFIRMADA" : "RESERVA_RECHAZADA",
                aceptar ? "Reserva confirmada" : "Reserva rechazada",
                obs != null ? obs : (aceptar ? "Tu solicitud fue aprobada." : "Tu solicitud no pudo ser aprobada."),
                reserva.getId());

        return detalle(reserva);
    }

    @Override
    public ReservaResponseDto cancelar(UsuarioActual actual, Long id, String observacion) {
        String obs = limpiar(observacion);

        Reserva reserva = transaccion.execute(status -> {
            Reserva r = buscar(id);
            boolean esDueno = actual.esElMismo(r.getUsuarioId());

            if (esDueno) {
                if (!actual.tienePermiso(Permisos.RESERVA_CANCELAR_PROPIA)
                        && !actual.tienePermiso(Permisos.RESERVA_GESTIONAR)) {
                    throw ApiException.accesoDenegado("No tienes permiso para cancelar reservas");
                }
            } else if (!actual.tienePermiso(Permisos.RESERVA_GESTIONAR)) {
                throw ApiException.accesoDenegado("No puedes cancelar la reserva de otra persona");
            }

            if (r.getEstado() != EstadoReserva.PENDIENTE && r.getEstado() != EstadoReserva.CONFIRMADA) {
                throw ApiException.conflicto("La reserva ya no se puede cancelar");
            }

            r.setEstado(EstadoReserva.CANCELADA);
            r.setGestionadaPorId(esDueno ? null : actual.id());
            r.setObservacion(obs);
            Reserva guardada = reservaRepository.save(r);
            finanzas.devolverPagos(guardada.getId(), guardada.getUsuarioId(), "cancelada");
            return guardada;
        });

        if (!actual.esElMismo(reserva.getUsuarioId())) {
            notificaciones.avisarAlVecino(
                    reserva.getUsuarioId(),
                    "RESERVA_CANCELADA",
                    "Reserva cancelada",
                    obs != null ? obs : "Tu reserva fue cancelada por la Directiva.",
                    reserva.getId());
        }

        return detalle(reserva);
    }

    // Auxiliares

    private Reserva buscar(Long id) {
        return reservaRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("No existe la reserva con id " + id));
    }

    private RecintoRemotoDto buscarRecintoActivo(Long recintoId) {
        RecintoRemotoDto recinto;
        try {
            recinto = recintosClient.obtener(recintoId);
        } catch (FeignException.NotFound e) {
            throw ApiException.reglaDeNegocio("El recinto no está disponible");
        } catch (FeignException e) {
            throw ApiException.servicioNoDisponible("No se pudo consultar el recinto. Intenta nuevamente");
        }
        if (recinto == null || !Boolean.TRUE.equals(recinto.getActivo())) {
            throw ApiException.reglaDeNegocio("El recinto no está disponible");
        }
        return recinto;
    }

    private ReservaResponseDto detalle(Reserva reserva) {
        return enriquecer(List.of(reserva)).get(0);
    }

    private List<ReservaResponseDto> enriquecer(List<Reserva> reservas) {
        if (reservas.isEmpty()) {
            return List.of();
        }
        Map<Long, RecintoRemotoDto> recintos = cargarRecintos();
        Map<Long, UsuarioResumenRemotoDto> usuarios = cargarUsuarios(reservas);

        return reservas.stream().map(reserva -> {
            ReservaResponseDto dto = reservaMapper.toDto(reserva);
            dto.setRecinto(recintos.get(reserva.getRecintoId()));
            dto.setSolicitante(usuarios.get(reserva.getUsuarioId()));
            return dto;
        }).toList();
    }

    private Map<Long, RecintoRemotoDto> cargarRecintos() {
        try {
            return recintosClient.listar().stream()
                    .collect(Collectors.toMap(RecintoRemotoDto::getId, Function.identity(), (a, b) -> a));
        } catch (Exception e) {
            return Map.of();
        }
    }

    private Map<Long, UsuarioResumenRemotoDto> cargarUsuarios(List<Reserva> reservas) {
        List<Long> ids = reservas.stream().map(Reserva::getUsuarioId).distinct().toList();
        try {
            return usuariosClient.resumenes(ids).stream()
                    .collect(Collectors.toMap(UsuarioResumenRemotoDto::getId, Function.identity(), (a, b) -> a));
        } catch (Exception e) {
            return Map.of();
        }
    }

    private static String limpiar(String observacion) {
        return (observacion == null || observacion.isBlank()) ? null : observacion.trim();
    }

}
