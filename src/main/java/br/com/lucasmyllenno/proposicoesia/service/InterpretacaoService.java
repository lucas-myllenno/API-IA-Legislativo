package br.com.lucasmyllenno.proposicoesia.service;

import br.com.lucasmyllenno.proposicoesia.domain.LinhaDoTempo;
import br.com.lucasmyllenno.proposicoesia.domain.InterpretadorIA;
import br.com.lucasmyllenno.proposicoesia.domain.Interpretacao;
import br.com.lucasmyllenno.proposicoesia.domain.camara.dto.ProposicaoDetalheDto;
import br.com.lucasmyllenno.proposicoesia.shared.erro.Excecoes;
import br.com.lucasmyllenno.proposicoesia.domain.InterpretadorIA.EsquemaJson;
import br.com.lucasmyllenno.proposicoesia.domain.InterpretadorIA.EsquemaJson.Campo;
import br.com.lucasmyllenno.proposicoesia.domain.FonteProposicoes;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

/**
 * Orquestra a interpretação: busca os dados oficiais, monta o contexto
 * fechado, chama a IA com saída estruturada, valida o JSON e cacheia.
 *
 * <p>A chave do cache inclui a data da última tramitação: se a proposição
 * andar, a interpretação antiga invalida sozinha.</p>
 */
@Service
public class InterpretacaoService {

    private static final EsquemaJson ESQUEMA_INTERPRETACAO = new EsquemaJson(Map.of(
            "resumoSimples", Campo.texto(),
            "oQueMudaNaPratica", Campo.listaDeTexto(),
            "quemAfeta", Campo.listaDeTexto(),
            "situacaoAtual", Campo.texto(),
            "proximosPassosProvaveis", Campo.listaDeTexto(),
            "pontosDeAtencao", Campo.listaDeTexto(),
            "confianca", Campo.texto()));

    private static final EsquemaJson ESQUEMA_LINHA_DO_TEMPO = new EsquemaJson(Map.of(
            "marcos", Campo.listaDeObjetos(Map.of(
                    "data", Campo.texto(),
                    "titulo", Campo.texto(),
                    "explicacao", Campo.texto()))));

    private final FonteProposicoes fonte;
    private final InterpretadorIA ia;
    private final PromptBuilder prompts;
    private final ObjectMapper json;
    private final CacheManager caches;
    private final Executor executor;

    public InterpretacaoService(FonteProposicoes fonte, InterpretadorIA ia, PromptBuilder prompts,
                                ObjectMapper json, CacheManager caches, @org.springframework.beans.factory.annotation.Qualifier("executorParalelo") Executor executorParalelo) {
        this.fonte = fonte;
        this.ia = ia;
        this.prompts = prompts;
        this.json = json;
        this.caches = caches;
        this.executor = executorParalelo;
    }

    public Interpretacao.Resposta interpretar(long id) {
        var detalheF = CompletableFuture.supplyAsync(() -> fonte.detalhe(id), executor);
        var autoresF = CompletableFuture.supplyAsync(() -> fonte.autores(id), executor);
        var temasF = CompletableFuture.supplyAsync(() -> fonte.temas(id), executor);
        ProposicaoDetalheDto detalhe = detalheF.join();

        String chave = chaveCache(id, detalhe);
        Cache cache = caches.getCache("interpretacao");
        Interpretacao.Resposta emCache = cache == null ? null : cache.get(chave, Interpretacao.Resposta.class);
        if (emCache != null) {
            return emCache;
        }

        String prompt = prompts.promptInterpretacao(detalhe, autoresF.join(), temasF.join());
        Interpretacao.Conteudo conteudo = gerarValidado(prompt, ESQUEMA_INTERPRETACAO, Interpretacao.Conteudo.class);

        var resposta = new Interpretacao.Resposta(id, identificacao(detalhe), conteudo,
                List.of(detalhe.uri()), OffsetDateTime.now(), ia.modelo());
        if (cache != null) {
            cache.put(chave, resposta);
        }
        return resposta;
    }

    public LinhaDoTempo.Resposta linhaDoTempo(long id) {
        var detalheF = CompletableFuture.supplyAsync(() -> fonte.detalhe(id), executor);
        var tramitacoesF = CompletableFuture.supplyAsync(() -> fonte.tramitacoes(id), executor);
        ProposicaoDetalheDto detalhe = detalheF.join();

        String chave = chaveCache(id, detalhe);
        Cache cache = caches.getCache("linhaDoTempo");
        LinhaDoTempo.Resposta emCache = cache == null ? null : cache.get(chave, LinhaDoTempo.Resposta.class);
        if (emCache != null) {
            return emCache;
        }

        String prompt = prompts.promptLinhaDoTempo(detalhe, tramitacoesF.join());
        LinhaDoTempo.Conteudo conteudo = gerarValidado(prompt, ESQUEMA_LINHA_DO_TEMPO, LinhaDoTempo.Conteudo.class);

        var resposta = new LinhaDoTempo.Resposta(id, identificacao(detalhe), conteudo.marcos(),
                List.of(detalhe.uri()), OffsetDateTime.now(), ia.modelo());
        if (cache != null) {
            cache.put(chave, resposta);
        }
        return resposta;
    }

    /** Chama a IA e valida o JSON; em caso de JSON inválido, tenta uma vez com o erro no prompt. */
    private <T> T gerarValidado(String prompt, EsquemaJson esquema, Class<T> tipo) {
        String bruto = ia.gerarJson(prompts.systemPrompt(), prompt, esquema);
        try {
            return json.readValue(bruto, tipo);
        } catch (JsonProcessingException primeiraFalha) {
            String promptCorrecao = prompt + "\n\nSua resposta anterior não era JSON válido no schema "
                    + "esperado (" + primeiraFalha.getOriginalMessage() + "). Responda novamente, "
                    + "apenas com o JSON.";
            String bruto2 = ia.gerarJson(prompts.systemPrompt(), promptCorrecao, esquema);
            try {
                return json.readValue(bruto2, tipo);
            } catch (JsonProcessingException segundaFalha) {
                throw new Excecoes.InterpretacaoInvalida(segundaFalha.getOriginalMessage(), segundaFalha);
            }
        }
    }

    private String chaveCache(long id, ProposicaoDetalheDto detalhe) {
        String ultimaTramitacao = detalhe.statusProposicao() == null
                ? "sem-status" : String.valueOf(detalhe.statusProposicao().dataHora());
        return id + "|" + ultimaTramitacao;
    }

    private String identificacao(ProposicaoDetalheDto dto) {
        return dto.siglaTipo() + " " + dto.numero() + "/" + dto.ano();
    }
}
