package br.com.lucasmyllenno.proposicoesia.domain;

import br.com.lucasmyllenno.proposicoesia.domain.camara.dto.AutorDto;
import br.com.lucasmyllenno.proposicoesia.domain.camara.dto.ProposicaoDetalheDto;
import br.com.lucasmyllenno.proposicoesia.domain.camara.dto.ProposicaoResumoDto;
import br.com.lucasmyllenno.proposicoesia.domain.camara.dto.TemaDto;
import br.com.lucasmyllenno.proposicoesia.domain.camara.dto.TramitacaoDto;
import java.util.List;

/**
 * Porta de saída para a fonte oficial de proposições.
 *
 * <p>Hoje a implementação é a Câmara dos Deputados; amanhã o Senado entra
 * como outra implementação sem o domínio perceber.</p>
 */
public interface FonteProposicoes {

    /** Busca proposições por palavra-chave, ano e tipo (PL, PEC, MPV...). */
    List<ProposicaoResumoDto> buscar(String palavraChave, Integer ano, String tipo, int pagina, int itens);

    /** Detalhe completo de uma proposição. Lança NaoEncontrada se não existir. */
    ProposicaoDetalheDto detalhe(long id);

    /** Autores da proposição, na ordem de assinatura. */
    List<AutorDto> autores(long id);

    /** Temas oficiais da proposição. */
    List<TemaDto> temas(long id);

    /** Histórico de tramitação, do mais antigo para o mais recente. */
    List<TramitacaoDto> tramitacoes(long id);
}
