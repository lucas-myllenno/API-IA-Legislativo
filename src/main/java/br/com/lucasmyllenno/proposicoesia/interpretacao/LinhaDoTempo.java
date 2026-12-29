package br.com.lucasmyllenno.proposicoesia.interpretacao;

import java.time.OffsetDateTime;
import java.util.List;

/** Marcos da tramitação agrupados e traduzidos pela IA. */
public final class LinhaDoTempo {

    private LinhaDoTempo() {
    }

    /** Um marco reconhecível pelo cidadão (apresentação, votação, aprovação...). */
    public record Marco(String data, String titulo, String explicacao) {
    }

    /** JSON estruturado devolvido pelo GenAI. */
    public record Conteudo(List<Marco> marcos) {
    }

    /** Resposta pública com rastreabilidade. */
    public record Resposta(
            long proposicaoId,
            String identificacao,
            List<Marco> marcos,
            List<String> fontes,
            OffsetDateTime geradoEm,
            String modelo) {
    }
}
