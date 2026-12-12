package cl.zaror.finanzas.service.impl;

import cl.zaror.finanzas.dto.remote.ReservaRemotaDto;
import cl.zaror.finanzas.dto.request.PagoRequestDto;
import cl.zaror.finanzas.dto.response.PagoResponseDto;
import cl.zaror.finanzas.exception.ApiException;
import cl.zaror.finanzas.integration.AccesoReserva;
import cl.zaror.finanzas.integration.NotificacionesIntegracion;
import cl.zaror.finanzas.integration.ReservasIntegracion;
import cl.zaror.finanzas.mapper.PagoMapper;
import cl.zaror.finanzas.model.MetodoPago;
import cl.zaror.finanzas.model.Pago;
import cl.zaror.finanzas.repository.PagoRepository;
import cl.zaror.finanzas.security.UsuarioActual;
import cl.zaror.finanzas.service.EstadoPagoCalculadora;
import cl.zaror.finanzas.service.PagoService;
import cl.zaror.finanzas.storage.ComprobanteDescarga;
import cl.zaror.finanzas.storage.ComprobanteStorage;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Set;

@Service
public class PagoImpl implements PagoService {

    private static final Set<String> ESTADOS_VIGENTES = Set.of("PENDIENTE", "CONFIRMADA");

    private static final Sort MAS_RECIENTES_PRIMERO = Sort.by(Sort.Direction.DESC, "fechaPago");

    private final PagoRepository pagoRepository;

    private final ReservasIntegracion reservas;

    private final AccesoReserva accesoReserva;

    private final NotificacionesIntegracion notificaciones;

    private final PagoMapper pagoMapper;

    private final ComprobanteStorage comprobanteStorage;

    /** SERIALIZABLE para que dos pagos simultáneos no puedan superar juntos lo que falta por pagar. */
    private final TransactionTemplate transaccionSerializable;

    public PagoImpl(PagoRepository pagoRepository,
                    ReservasIntegracion reservas,
                    AccesoReserva accesoReserva,
                    NotificacionesIntegracion notificaciones,
                    PagoMapper pagoMapper,
                    ComprobanteStorage comprobanteStorage,
                    PlatformTransactionManager transactionManager) {
        this.pagoRepository = pagoRepository;
        this.reservas = reservas;
        this.accesoReserva = accesoReserva;
        this.notificaciones = notificaciones;
        this.pagoMapper = pagoMapper;
        this.comprobanteStorage = comprobanteStorage;
        this.transaccionSerializable = new TransactionTemplate(transactionManager);
        this.transaccionSerializable.setIsolationLevel(TransactionDefinition.ISOLATION_SERIALIZABLE);
    }

    @Override
    public PagoResponseDto registrar(UsuarioActual actual, PagoRequestDto dto) {
        ReservaRemotaDto reserva = reservas.obtener(dto.getReservaId());
        if (!ESTADOS_VIGENTES.contains(reserva.getEstado())) {
            throw ApiException.reglaDeNegocio(
                    "Solo se registran pagos sobre reservas pendientes o confirmadas");
        }
        long montoTotal = reserva.getMontoTotal() == null ? 0 : reserva.getMontoTotal();

        Pago guardado = transaccionSerializable.execute(status -> {
            long pagado = pagoRepository.sumarVigentes(reserva.getId());
            long pendiente = EstadoPagoCalculadora.pendiente(montoTotal, pagado);
            if (dto.getMonto() > pendiente) {
                throw ApiException.reglaDeNegocio("El monto supera lo que falta por pagar ($" + pendiente + ")");
            }

            Pago pago = new Pago();
            pago.setReservaId(reserva.getId());
            pago.setMonto(dto.getMonto());
            pago.setMetodo(dto.getMetodo() == null ? MetodoPago.EFECTIVO : dto.getMetodo());
            pago.setFechaPago(System.currentTimeMillis());
            pago.setObservacion(limpiar(dto.getObservacion()));
            pago.setRegistradoPorId(actual.id());
            pago.setDevuelto(false);
            return pagoRepository.save(pago);
        });

        notificaciones.enviar(
                List.of(reserva.getUsuarioId()),
                "PAGO_REGISTRADO",
                "Pago registrado",
                "Se registró un pago de $" + guardado.getMonto() + " asociado a tu reserva.",
                reserva.getId());

        return pagoMapper.toDto(guardado);
    }

    @Override
    public List<PagoResponseDto> listar() {
        return pagoMapper.toDtoList(pagoRepository.findAll(MAS_RECIENTES_PRIMERO));
    }

    @Override
    public List<PagoResponseDto> listarDeReserva(UsuarioActual actual, Long reservaId) {
        accesoReserva.exigir(actual, reservaId);
        return pagoMapper.toDtoList(pagoRepository.findByReservaId(reservaId, MAS_RECIENTES_PRIMERO));
    }

    @Override
    public long totalIngresos() {
        return pagoRepository.sumarIngresos();
    }

    @Override
    public PagoResponseDto adjuntarComprobante(Long pagoId, MultipartFile archivo) {
        Pago pago = buscar(pagoId);
        ComprobanteStorage.Almacenado nuevo = comprobanteStorage.guardar(archivo, "pago-" + pagoId);
        String anterior = pago.getComprobanteArchivo();

        pago.setComprobanteArchivo(nuevo.nombreArchivo());
        pago.setComprobanteTipo(nuevo.contentType());
        Pago guardado;
        try {
            guardado = pagoRepository.save(pago);
        } catch (RuntimeException e) {
            comprobanteStorage.eliminar(nuevo.nombreArchivo());
            throw e;
        }

        if (anterior != null) {
            comprobanteStorage.eliminar(anterior);
        }
        return pagoMapper.toDto(guardado);
    }

    @Override
    public ComprobanteDescarga obtenerComprobante(Long pagoId) {
        Pago pago = buscar(pagoId);
        if (pago.getComprobanteArchivo() == null) {
            throw ApiException.noEncontrado("El pago no tiene comprobante");
        }
        return new ComprobanteDescarga(comprobanteStorage.cargar(pago.getComprobanteArchivo()), pago.getComprobanteTipo());
    }

    private Pago buscar(Long id) {
        return pagoRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("No existe el pago con id " + id));
    }

    private static String limpiar(String texto) {
        return (texto == null || texto.isBlank()) ? null : texto.trim();
    }

}
