package br.com.lucasmyllenno.proposicoesia.service;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.lucasmyllenno.proposicoesia.domain.camara.dto.ProposicaoDetalheDto;
import br.com.lucasmyllenno.proposicoesia.domain.camara.dto.TramitacaoDto;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class PromptBuilderTest {

    private final PromptBuilder prompts = new PromptBuilder();

    private ProposicaoDetalheDto detalhe(String ementaDetalhada) {
        return new ProposicaoDetalheDto(1L, "uri", "PL", 123, 2026,
                "Dispõe sobre transporte por aplicativo.", ementaDetalhada, null,
                "2026-01-10", null,
                new ProposicaoDetalheDto.StatusProposicao(
                        "2026-02-01T10:00", "CCJC", "Aguardando parecer", "Tramitando", "Despacho"));
    }

    @Test
    void ementaDetalhadaAusenteViraNaoDisponivel() {
        String prompt = prompts.promptInterpretacao(detalhe(null), List.of(), List.of());
        assertThat(prompt).contains("Ementa detalhada: não disponível");
        assertThat(prompt).contains("PL 123/2026");
    }

    @Test
    void linhaDoTempoCortaTramitacoesAntigas() {
        List<TramitacaoDto> muitas = IntStream.rangeClosed(1, 40)
                .mapToObj(i -> new TramitacaoDto("2026-01-%02d".formatted(Math.min(i, 28)),
                        i, "MESA", "Evento " + i, "Tramitando", "Despacho " + i))
                .toList();
        String prompt = prompts.promptLinhaDoTempo(detalhe("x"), muitas);
        assertThat(prompt).contains("Evento 40");
        assertThat(prompt).doesNotContain("Evento 1 |");
    }
}
