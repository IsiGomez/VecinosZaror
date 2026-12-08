package cl.zaror.finanzas.service.impl;

import cl.zaror.finanzas.dto.request.GastoRequestDto;
import cl.zaror.finanzas.dto.response.GastoResponseDto;
import cl.zaror.finanzas.exception.ApiException;
import cl.zaror.finanzas.mapper.GastoMapper;
import cl.zaror.finanzas.model.Gasto;
import cl.zaror.finanzas.repository.GastoRepository;
import cl.zaror.finanzas.security.UsuarioActual;
import cl.zaror.finanzas.service.GastoService;
import cl.zaror.finanzas.storage.ComprobanteDescarga;
import cl.zaror.finanzas.storage.ComprobanteStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GastoImpl implements GastoService {

    private static final Sort MAS_RECIENTES_PRIMERO = Sort.by(Sort.Direction.DESC, "fechaGasto");

    private final GastoRepository gastoRepository;

    private final GastoMapper gastoMapper;

    private final ComprobanteStorage comprobanteStorage;

    @Override
    public GastoResponseDto registrar(UsuarioActual actual, GastoRequestDto dto) {
        Gasto gasto = new Gasto();
        gasto.setCategoria(dto.getCategoria());
        gasto.setDescripcion(dto.getDescripcion().trim());
        gasto.setMonto(dto.getMonto());
        gasto.setFechaGasto(System.currentTimeMillis());
        gasto.setRegistradoPorId(actual.id());
        return gastoMapper.toDto(gastoRepository.save(gasto));
    }

    @Override
    public List<GastoResponseDto> listar() {
        return gastoMapper.toDtoList(gastoRepository.findAll(MAS_RECIENTES_PRIMERO));
    }

    @Override
    public long totalGastos() {
        return gastoRepository.sumarGastos();
    }

    @Override
    public GastoResponseDto adjuntarComprobante(Long gastoId, MultipartFile archivo) {
        Gasto gasto = buscar(gastoId);
        ComprobanteStorage.Almacenado nuevo = comprobanteStorage.guardar(archivo, "gasto-" + gastoId);
        String anterior = gasto.getComprobanteArchivo();

        gasto.setComprobanteArchivo(nuevo.nombreArchivo());
        gasto.setComprobanteTipo(nuevo.contentType());
        Gasto guardado;
        try {
            guardado = gastoRepository.save(gasto);
        } catch (RuntimeException e) {
            comprobanteStorage.eliminar(nuevo.nombreArchivo());
            throw e;
        }

        if (anterior != null) {
            comprobanteStorage.eliminar(anterior);
        }
        return gastoMapper.toDto(guardado);
    }

    @Override
    public ComprobanteDescarga obtenerComprobante(Long gastoId) {
        Gasto gasto = buscar(gastoId);
        if (gasto.getComprobanteArchivo() == null) {
            throw ApiException.noEncontrado("El gasto no tiene comprobante");
        }
        return new ComprobanteDescarga(comprobanteStorage.cargar(gasto.getComprobanteArchivo()), gasto.getComprobanteTipo());
    }

    private Gasto buscar(Long id) {
        return gastoRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("No existe el gasto con id " + id));
    }

}
