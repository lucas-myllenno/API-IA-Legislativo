package br.com.lucasmyllenno.proposicoesia.domain.camara.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Evento de tramitação (GET /proposicoes/{id}/tramitacoes). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TramitacaoDto(
        String dataHora,
        int sequencia,
        String siglaOrgao,
        String descricaoTramitacao,
        String descricaoSituacao,
        String despacho) {
}
