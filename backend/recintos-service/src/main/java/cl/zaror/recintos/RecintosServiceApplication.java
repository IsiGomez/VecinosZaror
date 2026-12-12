package cl.zaror.recintos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class RecintosServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(RecintosServiceApplication.class, args);
	}

}
