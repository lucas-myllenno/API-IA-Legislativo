package br.com.lucasmyllenno.proposicoesia.shared.dto;

import br.com.lucasmyllenno.proposicoesia.domain.camara.dto.AutorDto;
import br.com.lucasmyllenno.proposicoesia.domain.camara.dto.ProposicaoDetalheDto;
import br.com.lucasmyllenno.proposicoesia.domain.camara.dto.TemaDto;
import java.util.List;

/** Contrato público do detalhe, já com autores e temas agregados. */
public record ProposicaoDetalhe(
        long id,
        String identificacao,
        String ementa,
        String ementaDetalhada,
        String dataApresentacao,
        String situacaoAtual,
        String orgaoAtual,
        List<String> autores,
        List<String> temas,
        String urlInteiroTeor,
        String fonte) {

    public static ProposicaoDetalhe de(ProposicaoDetalheDto dto, List<AutorDto> autores, List<TemaDto> temas) {
        var status = dto.statusProposicao();
        return new ProposicaoDetalhe(
                dto.id(),
                dto.siglaTipo() + " " + dto.numero() + "/" + dto.ano(),
                dto.ementa(),
                dto.ementaDetalhada(),
                dto.dataApresentacao(),
                status == null ? null : status.descricaoSituacao(),
                status == null ? null : status.siglaOrgao(),
                autores.stream().map(AutorDto::nome).toList(),
                temas.stream().map(TemaDto::tema).toList(),
                dto.urlInteiroTeor(),
                dto.uri());
    }
}
