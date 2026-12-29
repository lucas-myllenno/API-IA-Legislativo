package br.com.lucasmyllenno.proposicoesia.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import io.netty.channel.ChannelOption;
import java.time.Duration;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

/**
 * Beans de infraestrutura: cliente HTTP da Câmara, cache e executor.
 */
@Configuration
@EnableConfigurationProperties({AppProperties.Camara.class, AppProperties.GenAi.class})
public class InfraConfig {

    /** WebClient apontando para a API da Câmara, com timeout de conexão e resposta. */
    @Bean
    WebClient camaraWebClient(AppProperties.Camara props) {
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, (int) props.timeout().toMillis())
                .responseTimeout(props.timeout());
        return WebClient.builder()
                .baseUrl(props.baseUrl())
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .build();
    }

    /**
     * Cache em memória (Caffeine). TTLs por cache definidos em
     * {@link br.com.lucasmyllenno.proposicoesia.proposicao.ProposicaoService}
     * e no serviço de interpretação via chaves que incluem a última tramitação.
     */
    @Bean
    CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager(
                "busca", "detalhe", "interpretacao", "linhaDoTempo");
        manager.setCaffeine(Caffeine.newBuilder()
                .maximumSize(1_000)
                .expireAfterWrite(Duration.ofDays(7)));
        return manager;
    }

    /** Executor com threads virtuais para buscar autores/temas/tramitações em paralelo. */
    @Bean
    Executor executorParalelo() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }
}
