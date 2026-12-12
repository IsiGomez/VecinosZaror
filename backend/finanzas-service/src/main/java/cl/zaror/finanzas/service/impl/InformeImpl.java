package cl.zaror.finanzas.service.impl;

import cl.zaror.finanzas.dto.request.InformeRequestDto;
import cl.zaror.finanzas.dto.response.InformeResponseDto;
import cl.zaror.finanzas.exception.ApiException;
import cl.zaror.finanzas.mapper.InformeMapper;
import cl.zaror.finanzas.model.InformeFinanciero;
import cl.zaror.finanzas.repository.GastoRepository;
import cl.zaror.finanzas.repository.InformeRepository;
import cl.zaror.finanzas.repository.PagoRepository;
import cl.zaror.finanzas.security.Permisos;
import cl.zaror.finanzas.security.UsuarioActual;
import cl.zaror.finanzas.service.InformeService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class InformeImpl implements InformeService {

    private final InformeRepository informeRepository;

    private final PagoRepository pagoRepository;

    private final GastoRepository gastoRepository;

    private final InformeMapper informeMapper;

    @Override
    @Transactional
    public InformeResponseDto generar(UsuarioActual actual, InformeRequestDto dto) {
        if (dto.getPeriodoFin() < dto.getPeriodoInicio()) {
            throw ApiException.solicitudInvalida("El término del período no puede ser antes del inicio");
        }

        long ingresos = pagoRepository.sumarIngresos(dto.getPeriodoInicio(), dto.getPeriodoFin());
        long gastos = gastoRepository.sumarGastos(dto.getPeriodoInicio(), dto.getPeriodoFin());

        InformeFinanciero informe = new InformeFinanciero();
        informe.setTitulo(dto.getTitulo().trim());
        informe.setPeriodoInicio(dto.getPeriodoInicio());
        informe.setPeriodoFin(dto.getPeriodoFin());
        informe.setTotalIngresos(ingresos);
        informe.setTotalGastos(gastos);
        informe.setSaldo(ingresos - gastos);
        informe.setObservaciones(dto.getObservaciones() == null || dto.getObservaciones().isBlank()
                ? null : dto.getObservaciones().trim());
        informe.setGeneradoPorId(actual.id());
        informe.setFechaGeneracion(System.currentTimeMillis());
        informe.setPublicado(false);

        return informeMapper.toDto(informeRepository.save(informe));
    }

    @Override
    @Transactional(readOnly = true)
    public List<InformeResponseDto> listar(UsuarioActual actual) {
        if (veBorradores(actual)) {
            return informeMapper.toDtoList(informeRepository.findAll(Sort.by(Sort.Direction.DESC, "fechaGeneracion")));
        }
        exigirVerPublicados(actual);
        return informeMapper.toDtoList(informeRepository.findByPublicadoTrue(Sort.by(Sort.Direction.DESC, "periodoFin")));
    }

    @Override
    @Transactional(readOnly = true)
    public InformeResponseDto obtener(UsuarioActual actual, Long id) {
        InformeFinanciero informe = buscar(id);
        if (!veBorradores(actual)) {
            exigirVerPublicados(actual);
            if (!Boolean.TRUE.equals(informe.getPublicado())) {
                throw ApiException.noEncontrado("No existe el informe con id " + id);
            }
        }
        return informeMapper.toDto(informe);
    }

    @Override
    @Transactional
    public InformeResponseDto cambiarPublicacion(Long id, boolean publicado) {
        InformeFinanciero informe = buscar(id);
        informe.setPublicado(publicado);
        return informeMapper.toDto(informeRepository.save(informe));
    }

    private static boolean veBorradores(UsuarioActual actual) {
        return actual.tienePermiso(Permisos.INFORME_PUBLICAR) || actual.tienePermiso(Permisos.INFORME_GENERAR);
    }

    private static void exigirVerPublicados(UsuarioActual actual) {
        if (!actual.tienePermiso(Permisos.INFORME_VER_PUBLICADOS)) {
            throw ApiException.accesoDenegado("No tienes permiso para ver informes");
        }
    }

    private InformeFinanciero buscar(Long id) {
        return informeRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("No existe el informe con id " + id));
    }

}
