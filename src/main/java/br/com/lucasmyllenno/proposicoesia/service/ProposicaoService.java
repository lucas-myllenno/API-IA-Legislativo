package br.com.lucasmyllenno.proposicoesia.service;

import br.com.lucasmyllenno.proposicoesia.domain.FonteProposicoes;
import br.com.lucasmyllenno.proposicoesia.shared.dto.ProposicaoDetalhe;
import br.com.lucasmyllenno.proposicoesia.shared.dto.ProposicaoResumo;
import br.com.lucasmyllenno.proposicoesia.shared.dto.Tramitacao;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

/**
 * Casos de uso de leitura (sem IA): busca, detalhe agregado e timeline.
 * São baratos e rápidos; a interpretação vive em outro serviço.
 */
@Service
public class ProposicaoService {

    private final FonteProposicoes fonte;
    private final Executor executor;

    public ProposicaoService(FonteProposicoes fonte, @org.springframework.beans.factory.annotation.Qualifier("executorParalelo") Executor executorParalelo) {
        this.fonte = fonte;
        this.executor = executorParalelo;
    }

    @Cacheable(value = "busca", key = "#palavraChave + '|' + #ano + '|' + #tipo + '|' + #pagina + '|' + #itens")
    public List<ProposicaoResumo> buscar(String palavraChave, Integer ano, String tipo, int pagina, int itens) {
        return fonte.buscar(palavraChave, ano, tipo, pagina, itens).stream()
                .map(ProposicaoResumo::de)
                .toList();
    }

    /** Detalhe + autores + temas, buscados em paralelo. */
    @Cacheable(value = "detalhe", key = "#id")
    public ProposicaoDetalhe detalhe(long id) {
        var detalhe = CompletableFuture.supplyAsync(() -> fonte.detalhe(id), executor);
        var autores = CompletableFuture.supplyAsync(() -> fonte.autores(id), executor);
        var temas = CompletableFuture.supplyAsync(() -> fonte.temas(id), executor);
        return ProposicaoDetalhe.de(detalhe.join(), autores.join(), temas.join());
    }

    public List<Tramitacao> tramitacoes(long id) {
        return fonte.tramitacoes(id).stream().map(Tramitacao::de).toList();
    }
}
