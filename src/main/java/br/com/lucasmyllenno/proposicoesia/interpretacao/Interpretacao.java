package br.com.lucasmyllenno.proposicoesia.interpretacao;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Contrato da interpretação. {@link Conteudo} é o que o modelo preenche
 * (validado contra o JSON schema); {@link Resposta} acrescenta os
 * metadados de rastreabilidade que o servidor controla.
 */
public final class Interpretacao {

    private Interpretacao() {
    }

    /** Confiança declarada pelo modelo conforme a riqueza da ementa. */
    public enum Confianca {
        ALTA, MEDIA, BAIXA
    }

    /** JSON estruturado devolvido pelo GenAI. */
    public record Conteudo(
            String resumoSimples,
            List<String> oQueMudaNaPratica,
            List<String> quemAfeta,
            String situacaoAtual,
            List<String> proximosPassosProvaveis,
            List<String> pontosDeAtencao,
            Confianca confianca) {
    }

    /** Resposta pública: conteúdo da IA + fontes e metadados. */
    public record Resposta(
            long proposicaoId,
            String identificacao,
            Conteudo interpretacao,
            List<String> fontes,
            OffsetDateTime geradoEm,
            String modelo) {
    }
}
