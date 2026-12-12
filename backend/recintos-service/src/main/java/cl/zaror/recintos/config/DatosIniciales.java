package cl.zaror.recintos.config;

import cl.zaror.recintos.model.Recinto;
import cl.zaror.recintos.repository.RecintoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class DatosIniciales {

    @Bean
    CommandLineRunner cargarRecintos(RecintoRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                repository.saveAll(List.of(
                        new Recinto(null, "Salón Multiuso", "Salón principal para eventos y celebraciones", 80, 45000L, true),
                        new Recinto(null, "Sala de Reuniones", "Sala para reuniones y talleres pequeños", 20, 15000L, true),
                        new Recinto(null, "Patio Techado", "Espacio techado para actividades al aire libre", 50, 25000L, true)
                ));
            }
        };
    }
}