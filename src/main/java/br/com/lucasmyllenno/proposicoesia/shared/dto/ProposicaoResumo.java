package br.com.lucasmyllenno.proposicoesia.shared.dto;

import br.com.lucasmyllenno.proposicoesia.domain.camara.dto.ProposicaoResumoDto;

/** Contrato público de um item de busca. */
public record ProposicaoResumo(long id, String identificacao, String ementa, String dataApresentacao) {

    public static ProposicaoResumo de(ProposicaoResumoDto dto) {
        return new ProposicaoResumo(dto.id(),
                dto.siglaTipo() + " " + dto.numero() + "/" + dto.ano(),
                dto.ementa(), dto.dataApresentacao());
    }
}
