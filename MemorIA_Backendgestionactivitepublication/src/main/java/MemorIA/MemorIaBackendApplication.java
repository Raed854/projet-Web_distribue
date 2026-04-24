package MemorIA;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "MemorIA.client")
public class MemorIaBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(MemorIaBackendApplication.class, args);
	}

}
