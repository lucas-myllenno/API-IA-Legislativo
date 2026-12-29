package br.com.lucasmyllenno.proposicoesia.domain.camara.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/** Envelope padrão da API da Câmara: {dados: [...], links: [...]}. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CamaraResposta<T>(List<T> dados) {
}
