package com.distribos.shared.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

  @Bean
  OpenAPI distribosOpenApi() {
    return new OpenAPI().info(new Info()
        .title("DistribOS Africa API")
        .version("0.1.0")
        .description("""
            Socle Sprint 0. Les ressources métier (clients, commandes, \
            stock, livraisons, factures, créances, paiements) seront \
            ajoutées dans les sprints suivants. Le tenant n'est jamais \
            fourni par le client."""));
  }
}
