package cl.zaror.usuarios.service.impl;

import cl.zaror.usuarios.dto.request.LoginRequestDto;
import cl.zaror.usuarios.dto.response.LoginResponseDto;
import cl.zaror.usuarios.exception.ApiException;
import cl.zaror.usuarios.mapper.UsuarioMapper;
import cl.zaror.usuarios.model.Permiso;
import cl.zaror.usuarios.model.Usuario;
import cl.zaror.usuarios.repository.UsuarioRepository;
import cl.zaror.usuarios.service.AuthService;
import cl.zaror.usuarios.service.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthImpl implements AuthService {

    private final UsuarioRepository usuarioRepository;

    private final PasswordEncoder passwordEncoder;

    private final JwtService jwtService;

    private final UsuarioMapper usuarioMapper;

    @Override
    @Transactional(readOnly = true)
    public LoginResponseDto login(LoginRequestDto dto) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(dto.getEmail().trim())
                .filter(u -> Boolean.TRUE.equals(u.getActivo()))
                .filter(u -> passwordEncoder.matches(dto.getClave(), u.getClaveHash()))
                .orElseThrow(ApiException::credencialesInvalidas);

        List<String> permisos = usuario.getRol().getPermisos().stream()
                .map(Permiso::getCodigo)
                .sorted()
                .toList();

        return new LoginResponseDto(
                jwtService.generar(usuario, permisos),
                "Bearer",
                jwtService.getExpiracionMs(),
                usuarioMapper.toDto(usuario),
                permisos);
    }

}
