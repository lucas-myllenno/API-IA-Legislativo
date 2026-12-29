package br.com.lucasmyllenno.proposicoesia.domain.camara;

import br.com.lucasmyllenno.proposicoesia.domain.camara.dto.AutorDto;
import br.com.lucasmyllenno.proposicoesia.domain.camara.dto.CamaraResposta;
import br.com.lucasmyllenno.proposicoesia.domain.camara.dto.ProposicaoDetalheDto;
import br.com.lucasmyllenno.proposicoesia.domain.camara.dto.ProposicaoResumoDto;
import br.com.lucasmyllenno.proposicoesia.domain.camara.dto.TemaDto;
import br.com.lucasmyllenno.proposicoesia.domain.camara.dto.TramitacaoDto;
import br.com.lucasmyllenno.proposicoesia.shared.erro.Excecoes;
import br.com.lucasmyllenno.proposicoesia.domain.FonteProposicoes;
import java.util.List;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

/**
 * Cliente da API de Dados Abertos da Câmara dos Deputados.
 *
 * <p>Camada anticorrupção: traduz o envelope {dados, links} e os erros HTTP
 * da Câmara para os tipos e exceções do domínio. Ninguém fora deste pacote
 * conhece detalhes do JSON oficial.</p>
 */
@Component
public class CamaraClient implements FonteProposicoes {

    private final WebClient webClient;

    public CamaraClient(WebClient camaraWebClient) {
        this.webClient = camaraWebClient;
    }

    @Override
    public List<ProposicaoResumoDto> buscar(String palavraChave, Integer ano, String tipo, int pagina, int itens) {
        CamaraResposta<ProposicaoResumoDto> resposta = get(
                uri -> uri.path("/proposicoes")
                        .queryParamIfPresent("keywords", java.util.Optional.ofNullable(palavraChave))
                        .queryParamIfPresent("ano", java.util.Optional.ofNullable(ano))
                        .queryParamIfPresent("siglaTipo", java.util.Optional.ofNullable(tipo))
                        .queryParam("pagina", pagina)
                        .queryParam("itens", itens)
                        .queryParam("ordem", "DESC")
                        .queryParam("ordenarPor", "id")
                        .build(),
                new ParameterizedTypeReference<>() {
                },
                null);
        return resposta.dados() == null ? List.of() : resposta.dados();
    }

    @Override
    public ProposicaoDetalheDto detalhe(long id) {
        // O detalhe vem como {dados: {...}} (objeto, não lista).
        EnvelopeDetalhe envelope = get(uri -> uri.path("/proposicoes/{id}").build(id),
                new ParameterizedTypeReference<EnvelopeDetalhe>() {
                }, id);
        if (envelope == null || envelope.dados() == null) {
            throw new Excecoes.NaoEncontrada(id);
        }
        return envelope.dados();
    }

    @Override
    public List<AutorDto> autores(long id) {
        return lista("/proposicoes/{id}/autores", id, new ParameterizedTypeReference<>() {
        });
    }

    @Override
    public List<TemaDto> temas(long id) {
        return lista("/proposicoes/{id}/temas", id, new ParameterizedTypeReference<>() {
        });
    }

    @Override
    public List<TramitacaoDto> tramitacoes(long id) {
        return lista("/proposicoes/{id}/tramitacoes", id, new ParameterizedTypeReference<>() {
        });
    }

    /** Envelope do detalhe: {dados: {...}}. */
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    private record EnvelopeDetalhe(ProposicaoDetalheDto dados) {
    }

    private <T> List<T> lista(String caminho, long id, ParameterizedTypeReference<CamaraResposta<T>> tipo) {
        CamaraResposta<T> resposta = get(uri -> uri.path(caminho).build(id), tipo, id);
        return resposta.dados() == null ? List.of() : resposta.dados();
    }

    private <T> T get(java.util.function.Function<org.springframework.web.util.UriBuilder, java.net.URI> uri,
                      ParameterizedTypeReference<T> tipo, Long idPara404) {
        try {
            return webClient.get()
                    .uri(uri)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, r -> r.createException())
                    .bodyToMono(tipo)
                    .block();
        } catch (WebClientResponseException.NotFound e) {
            if (idPara404 != null) {
                throw new Excecoes.NaoEncontrada(idPara404);
            }
            throw new Excecoes.FonteIndisponivel("recurso não encontrado", e);
        } catch (RuntimeException e) {
            throw new Excecoes.FonteIndisponivel(e.getMessage(), e);
        }
    }
}
