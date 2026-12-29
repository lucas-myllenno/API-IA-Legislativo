package br.com.lucasmyllenno.proposicoesia.domain.camara.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Tema oficial de uma proposição (GET /proposicoes/{id}/temas). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TemaDto(int codTema, String tema, int relevancia) {
}
