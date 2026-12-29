package br.com.lucasmyllenno.proposicoesia.controller;

import br.com.lucasmyllenno.proposicoesia.service.ProposicaoService;
import br.com.lucasmyllenno.proposicoesia.domain.Interpretacao;
import br.com.lucasmyllenno.proposicoesia.service.InterpretacaoService;
import br.com.lucasmyllenno.proposicoesia.domain.LinhaDoTempo;
import br.com.lucasmyllenno.proposicoesia.shared.dto.ProposicaoDetalhe;
import br.com.lucasmyllenno.proposicoesia.shared.dto.ProposicaoResumo;
import br.com.lucasmyllenno.proposicoesia.shared.dto.Tramitacao;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints públicos. Leitura (sem IA) e interpretação (com IA) são rotas
 * distintas para o cliente decidir quando pagar o custo da IA.
 */
@Validated
@RestController
@RequestMapping("/api/proposicoes")
@Tag(name = "Proposições", description = "Proposições da Câmara interpretadas em linguagem simples")
public class ProposicaoController {

    private final ProposicaoService proposicoes;
    private final InterpretacaoService interpretacoes;

    public ProposicaoController(ProposicaoService proposicoes, InterpretacaoService interpretacoes) {
        this.proposicoes = proposicoes;
        this.interpretacoes = interpretacoes;
    }

    @GetMapping
    @Operation(summary = "Busca proposições por palavra-chave, ano e tipo")
    public List<ProposicaoResumo> buscar(
            @RequestParam(required = false) String palavraChave,
            @RequestParam(required = false) Integer ano,
            @RequestParam(required = false) String tipo,
            @RequestParam(defaultValue = "1") @Min(1) int pagina,
            @RequestParam(defaultValue = "15") @Min(1) @Max(100) int itens) {
        return proposicoes.buscar(palavraChave, ano, tipo, pagina, itens);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalhe com autores, temas e situação atual")
    public ProposicaoDetalhe detalhe(@PathVariable long id) {
        return proposicoes.detalhe(id);
    }

    @GetMapping("/{id}/tramitacoes")
    @Operation(summary = "Histórico bruto de tramitação")
    public List<Tramitacao> tramitacoes(@PathVariable long id) {
        return proposicoes.tramitacoes(id);
    }

    @GetMapping("/{id}/interpretacao")
    @Operation(summary = "Explicação em linguagem simples (Google GenAI)")
    public Interpretacao.Resposta interpretacao(@PathVariable long id) {
        return interpretacoes.interpretar(id);
    }

    @GetMapping("/{id}/linha-do-tempo")
    @Operation(summary = "Marcos da tramitação resumidos pela IA")
    public LinhaDoTempo.Resposta linhaDoTempo(@PathVariable long id) {
        return interpretacoes.linhaDoTempo(id);
    }
}
