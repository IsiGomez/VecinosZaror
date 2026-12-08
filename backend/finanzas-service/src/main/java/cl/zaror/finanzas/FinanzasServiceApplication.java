package cl.zaror.finanzas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "cl.zaror.finanzas.client")
public class FinanzasServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(FinanzasServiceApplication.class, args);
    }

}
