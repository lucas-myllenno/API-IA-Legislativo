package br.com.lucasmyllenno.proposicoesia;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

/**
 * API que consome os Dados Abertos da Câmara dos Deputados e usa o
 * Google GenAI para interpretar proposições em linguagem simples.
 *
 * <p>Arquitetura: monólito modular em camadas, organizado por
 * funcionalidade, com as integrações externas (Câmara e GenAI) isoladas
 * atrás de interfaces. Ver ARQUITETURA.md na raiz do projeto.</p>
 */
@SpringBootApplication
@EnableCaching
public class ProposicoesIaApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProposicoesIaApplication.class, args);
    }
}
