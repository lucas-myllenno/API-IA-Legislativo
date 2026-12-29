package br.com.lucasmyllenno.proposicoesia.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import br.com.lucasmyllenno.proposicoesia.domain.camara.dto.ProposicaoDetalheDto;
import br.com.lucasmyllenno.proposicoesia.domain.FonteProposicoes;
import br.com.lucasmyllenno.proposicoesia.domain.InterpretadorIA;
import br.com.lucasmyllenno.proposicoesia.domain.Interpretacao;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;

class InterpretacaoServiceTest {

    private static final String JSON_VALIDO = """
            {"resumoSimples":"Resumo.","oQueMudaNaPratica":["a"],"quemAfeta":["b"],
             "situacaoAtual":"Tramitando.","proximosPassosProvaveis":["c"],
             "pontosDeAtencao":["d"],"confianca":"MEDIA"}
            """;

    private InterpretacaoService servicoComIaQueResponde(String... respostas) {
        FonteProposicoes fonte = mock(FonteProposicoes.class);
        when(fonte.detalhe(1L)).thenReturn(new ProposicaoDetalheDto(1L, "uri-fonte", "PL", 123, 2026,
                "Ementa.", null, null, "2026-01-10", null,
                new ProposicaoDetalheDto.StatusProposicao("2026-02-01T10:00", "CCJC", null, "Tramitando", null)));
        when(fonte.autores(1L)).thenReturn(List.of());
        when(fonte.temas(1L)).thenReturn(List.of());

        InterpretadorIA ia = mock(InterpretadorIA.class);
        when(ia.modelo()).thenReturn("modelo-teste");
        var stub = when(ia.gerarJson(anyString(), anyString(), any()));
        for (String resposta : respostas) {
            stub = stub.thenReturn(resposta);
        }

        return new InterpretacaoService(fonte, ia, new PromptBuilder(), new ObjectMapper(),
                new ConcurrentMapCacheManager("interpretacao", "linhaDoTempo"),
                Executors.newVirtualThreadPerTaskExecutor());
    }

    @Test
    void interpretaEDevolveComFonteEMetadados() {
        var resposta = servicoComIaQueResponde(JSON_VALIDO).interpretar(1L);
        assertThat(resposta.identificacao()).isEqualTo("PL 123/2026");
        assertThat(resposta.interpretacao().confianca()).isEqualTo(Interpretacao.Confianca.MEDIA);
        assertThat(resposta.fontes()).containsExactly("uri-fonte");
        assertThat(resposta.modelo()).isEqualTo("modelo-teste");
    }

    @Test
    void jsonInvalidoDisparaUmRetry() {
        var resposta = servicoComIaQueResponde("isto não é json", JSON_VALIDO).interpretar(1L);
        assertThat(resposta.interpretacao().resumoSimples()).isEqualTo("Resumo.");
    }
}
