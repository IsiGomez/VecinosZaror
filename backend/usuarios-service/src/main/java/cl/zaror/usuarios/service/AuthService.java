package cl.zaror.usuarios.service;

import cl.zaror.usuarios.dto.request.LoginRequestDto;
import cl.zaror.usuarios.dto.response.LoginResponseDto;

public interface AuthService {

    LoginResponseDto login(LoginRequestDto dto);

}
