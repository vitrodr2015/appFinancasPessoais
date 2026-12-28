package br.com.financas.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RelogioConfig {

    /** Único lugar de onde o sistema tira "agora" e "hoje", para os testes fixarem a data. */
    @Bean
    public Clock relogio(AppPropriedades propriedades) {
        return Clock.system(propriedades.fuso());
    }
}
