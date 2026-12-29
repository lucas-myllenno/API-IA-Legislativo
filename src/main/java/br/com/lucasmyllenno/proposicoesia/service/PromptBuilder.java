package br.com.lucasmyllenno.proposicoesia.service;

import br.com.lucasmyllenno.proposicoesia.domain.camara.dto.AutorDto;
import br.com.lucasmyllenno.proposicoesia.domain.camara.dto.ProposicaoDetalheDto;
import br.com.lucasmyllenno.proposicoesia.domain.camara.dto.TemaDto;
import br.com.lucasmyllenno.proposicoesia.domain.camara.dto.TramitacaoDto;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Prompts versionados no código. Três regras valem para todos:
 * contexto fechado (só os dados fornecidos), neutralidade e
 * saída estruturada. Ver ARQUITETURA.md, seção 6.
 */
@Component
public class PromptBuilder {

    /** Máximo de tramitações enviadas ao modelo (as mais recentes). */
    static final int MAX_TRAMITACOES = 15;

    public String systemPrompt() {
        return """
                Você é um assistente que explica proposições legislativas brasileiras para
                cidadãos sem formação jurídica.

                Regras invioláveis:
                1. Use SOMENTE as informações do bloco DADOS. Se algo não estiver nos
                   dados, diga que não consta — nunca complete com conhecimento próprio.
                2. Seja neutro: descreva o que a proposição propõe, sem elogiar, criticar,
                   apoiar ou se opor. Não preveja se ela será aprovada.
                3. Escreva em português brasileiro simples, frases curtas, sem juridiquês.
                   Se um termo técnico for inevitável, explique-o entre parênteses.
                4. Diferencie fato de inferência: a situação atual e os autores são fatos
                   dos dados; "quem afeta" e "próximos passos" são leituras suas a partir
                   da ementa — formule com cautela ("pela ementa, afetaria...").
                5. Se a ementa for vaga ou insuficiente, declare confiança BAIXA e aponte
                   o que falta em pontosDeAtencao.
                6. Responda apenas no formato JSON definido pelo schema.
                """;
    }

    /** Prompt de interpretação com o contexto fechado da proposição. */
    public String promptInterpretacao(ProposicaoDetalheDto dto, List<AutorDto> autores, List<TemaDto> temas) {
        var status = dto.statusProposicao();
        return """
                Explique a proposição abaixo para um cidadão comum.

                === DADOS (fonte: API de Dados Abertos da Câmara dos Deputados) ===
                Identificação: %s %d/%d
                Data de apresentação: %s
                Autores: %s
                Temas oficiais: %s
                Ementa: %s
                Ementa detalhada: %s
                Situação atual: %s
                Órgão atual: %s
                Último despacho: %s
                === FIM DOS DADOS ===

                Preencha:
                - resumoSimples: 2 a 3 frases, o que o projeto quer fazer.
                - oQueMudaNaPratica: até 4 itens concretos, se a ementa permitir.
                - quemAfeta: grupos diretamente mencionados ou claramente implicados.
                - situacaoAtual: traduza a situação e o órgão para linguagem comum.
                - proximosPassosProvaveis: o caminho típico a partir da situação atual,
                  sem prever resultado.
                - pontosDeAtencao: o que a ementa NÃO esclarece (prazos, custos,
                  exceções, regulamentação pendente).
                - confianca: ALTA se a ementa detalha a proposta; MEDIA se resume bem mas
                  deixa lacunas; BAIXA se é vaga ou genérica.
                """.formatted(
                dto.siglaTipo(), dto.numero(), dto.ano(),
                ouNaoDisponivel(dto.dataApresentacao()),
                autores.isEmpty() ? "não disponível"
                        : autores.stream().map(AutorDto::nome).collect(Collectors.joining(", ")),
                temas.isEmpty() ? "não disponível"
                        : temas.stream().map(TemaDto::tema).collect(Collectors.joining(", ")),
                ouNaoDisponivel(dto.ementa()),
                ouNaoDisponivel(dto.ementaDetalhada()),
                status == null ? "não disponível" : ouNaoDisponivel(status.descricaoSituacao()),
                status == null ? "não disponível" : ouNaoDisponivel(status.siglaOrgao()),
                status == null ? "não disponível" : ouNaoDisponivel(status.despacho()));
    }

    /** Prompt da linha do tempo: agrupar burocracia, devolver só marcos. */
    public String promptLinhaDoTempo(ProposicaoDetalheDto dto, List<TramitacaoDto> tramitacoes) {
        List<TramitacaoDto> recentes = tramitacoes.size() > MAX_TRAMITACOES
                ? tramitacoes.subList(tramitacoes.size() - MAX_TRAMITACOES, tramitacoes.size())
                : tramitacoes;
        String eventos = recentes.stream()
                .map(t -> "%s | %s | %s | %s".formatted(
                        ouNaoDisponivel(t.dataHora()), ouNaoDisponivel(t.siglaOrgao()),
                        ouNaoDisponivel(t.descricaoTramitacao()), ouNaoDisponivel(t.despacho())))
                .collect(Collectors.joining("\n"));
        return """
                Abaixo está o histórico de tramitação da proposição %s %d/%d, do mais antigo
                para o mais recente. Agrupe os eventos burocráticos repetidos e devolva
                apenas os marcos que um cidadão reconheceria como progresso ou mudança:
                apresentação, distribuição a comissões, pareceres, votações, aprovações,
                envio a outra Casa, sanção/veto, arquivamento.

                Para cada marco: data, título curto em linguagem simples e uma frase
                explicando o que aconteceu. Não invente eventos; se um período não tiver
                marcos, simplesmente não o represente.

                === TRAMITAÇÕES ===
                %s
                === FIM ===
                """.formatted(dto.siglaTipo(), dto.numero(), dto.ano(), eventos);
    }

    private String ouNaoDisponivel(String valor) {
        return valor == null || valor.isBlank() ? "não disponível" : valor.strip();
    }
}
