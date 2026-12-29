package br.com.lucasmyllenno.proposicoesia.domain.camara.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Autor de uma proposição (GET /proposicoes/{id}/autores). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AutorDto(String nome, String tipo, int ordemAssinatura, boolean proponente) {
}
