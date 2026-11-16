package br.com.rfsoft.camelocare.workshop;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@OpenAPIDefinition(info = @Info(title = "CameloCare — Workshop API", version = "1.0.0",
        description = "Workshop Service. Oficinas, capacidade diária e categorias."))
@SpringBootApplication
public class WorkshopServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(WorkshopServiceApplication.class, args);
    }
}
