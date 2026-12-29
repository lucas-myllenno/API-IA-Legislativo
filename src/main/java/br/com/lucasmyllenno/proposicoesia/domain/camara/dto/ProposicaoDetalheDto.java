package br.com.lucasmyllenno.proposicoesia.domain.camara.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Detalhe de uma proposição (GET /proposicoes/{id}). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProposicaoDetalheDto(
        long id,
        String uri,
        String siglaTipo,
        int numero,
        int ano,
        String ementa,
        String ementaDetalhada,
        String keywords,
        String dataApresentacao,
        String urlInteiroTeor,
        StatusProposicao statusProposicao) {

    /** Situação atual da proposição. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record StatusProposicao(
            String dataHora,
            String siglaOrgao,
            String descricaoTramitacao,
            String descricaoSituacao,
            String despacho) {
    }
}
