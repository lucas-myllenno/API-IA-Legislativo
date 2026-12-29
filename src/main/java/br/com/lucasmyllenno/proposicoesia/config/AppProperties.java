package br.com.lucasmyllenno.proposicoesia.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configurações externas da aplicação (application.yml / variáveis de ambiente).
 */
public final class AppProperties {

    private AppProperties() {
    }

    /** API de Dados Abertos da Câmara dos Deputados. */
    @ConfigurationProperties(prefix = "camara")
    public record Camara(String baseUrl, Duration timeout) {
    }

    /** Google GenAI (Gemini). A chave vem de GOOGLE_API_KEY. */
    @ConfigurationProperties(prefix = "genai")
    public record GenAi(String apiKey, String modelo, float temperatura) {
    }
}
