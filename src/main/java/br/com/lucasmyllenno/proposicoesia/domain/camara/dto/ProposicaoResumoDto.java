package br.com.lucasmyllenno.proposicoesia.domain.camara.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Item da busca de proposições (GET /proposicoes). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProposicaoResumoDto(
        long id,
        String uri,
        String siglaTipo,
        int numero,
        int ano,
        String ementa,
        String dataApresentacao) {
}
