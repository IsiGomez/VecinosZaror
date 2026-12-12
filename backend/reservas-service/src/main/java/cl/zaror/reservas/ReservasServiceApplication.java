package cl.zaror.reservas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "cl.zaror.reservas.client")
public class ReservasServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReservasServiceApplication.class, args);
    }

}
