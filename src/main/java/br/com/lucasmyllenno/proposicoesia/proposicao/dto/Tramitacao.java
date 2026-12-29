package br.com.lucasmyllenno.proposicoesia.proposicao.dto;

import br.com.lucasmyllenno.proposicoesia.camara.dto.TramitacaoDto;

/** Evento da timeline de tramitação (equivalente a um commit). */
public record Tramitacao(String dataHora, String orgao, String descricao, String situacao, String despacho) {

    public static Tramitacao de(TramitacaoDto dto) {
        return new Tramitacao(dto.dataHora(), dto.siglaOrgao(),
                dto.descricaoTramitacao(), dto.descricaoSituacao(), dto.despacho());
    }
}
