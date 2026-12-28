package br.com.financas.config;

import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
@EnableAsync
public class FilaDeEmailConfig {

    /** Uma linha de execução só: os pedidos de recuperação são atendidos na ordem em que chegam. */
    @Bean
    ThreadPoolTaskExecutor filaDeEmail() {
        ThreadPoolTaskExecutor fila = new ThreadPoolTaskExecutor();
        fila.setCorePoolSize(1);
        fila.setMaxPoolSize(1);
        fila.setQueueCapacity(500);
        fila.setThreadNamePrefix("email-");
        fila.setRejectedExecutionHandler((tarefa, executor) ->
                LoggerFactory.getLogger(FilaDeEmailConfig.class).warn("Fila de e-mail cheia; pedido descartado."));
        return fila;
    }
}
