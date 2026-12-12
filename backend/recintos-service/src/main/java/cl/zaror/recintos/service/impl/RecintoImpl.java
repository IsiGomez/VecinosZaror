package cl.zaror.recintos.service.impl;

import cl.zaror.recintos.dto.request.RecintoRequestDto;
import cl.zaror.recintos.dto.response.RecintoResponseDto;
import cl.zaror.recintos.exception.ApiException;
import cl.zaror.recintos.mapper.RecintoMapper;
import cl.zaror.recintos.model.Recinto;
import cl.zaror.recintos.repository.RecintoRepository;
import cl.zaror.recintos.service.RecintoService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RecintoImpl implements RecintoService {

    private final RecintoRepository recintoRepository;

    private final RecintoMapper recintoMapper;

    @Override
    @Transactional(readOnly = true)
    public List<RecintoResponseDto> listar() {
        return recintoMapper.toDtoList(recintoRepository.findAll(Sort.by("nombre")));
    }

    @Override
    @Transactional(readOnly = true)
    public RecintoResponseDto obtener(Long id) {
        return recintoMapper.toDto(buscarPorId(id));
    }

    @Override
    @Transactional
    public RecintoResponseDto crear(RecintoRequestDto dto) {
        String nombre = dto.getNombre().trim();
        if (recintoRepository.existsByNombreIgnoreCase(nombre)) {
            throw ApiException.conflicto("Ya existe un recinto con ese nombre");
        }

        Recinto recinto = new Recinto();
        recinto.setNombre(nombre);
        recinto.setDescripcion(descripcionONada(dto.getDescripcion()));
        recinto.setCapacidadPersonas(dto.getCapacidadPersonas());
        recinto.setTarifaBase(dto.getTarifaBase());
        recinto.setActivo(dto.getActivo() == null ? Boolean.TRUE : dto.getActivo());

        return recintoMapper.toDto(recintoRepository.save(recinto));
    }

    @Override
    @Transactional
    public RecintoResponseDto actualizar(Long id, RecintoRequestDto dto) {
        Recinto recinto = buscarPorId(id);

        String nombre = dto.getNombre().trim();
        if (recintoRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw ApiException.conflicto("Ya existe un recinto con ese nombre");
        }

        recinto.setNombre(nombre);
        recinto.setDescripcion(descripcionONada(dto.getDescripcion()));
        recinto.setCapacidadPersonas(dto.getCapacidadPersonas());
        recinto.setTarifaBase(dto.getTarifaBase());
        if (dto.getActivo() != null) {
            recinto.setActivo(dto.getActivo());
        }

        return recintoMapper.toDto(recintoRepository.save(recinto));
    }

    private Recinto buscarPorId(Long id) {
        return recintoRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("Recinto no encontrado"));
    }

    private static String descripcionONada(String descripcion) {
        return descripcion == null ? "" : descripcion.trim();
    }

}
