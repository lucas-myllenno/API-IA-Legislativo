package br.com.lucasmyllenno.proposicoesia.interpretacao;

import java.util.Map;

/**
 * Porta de saída para o modelo de linguagem.
 *
 * <p>Hoje a implementação é o Google GenAI; trocar por outro provedor ou
 * por um modelo local (Ollama) não toca no domínio.</p>
 */
public interface InterpretadorIA {

    /**
     * Gera uma resposta em JSON estruturado a partir do system prompt,
     * do prompt do usuário e do schema esperado.
     *
     * @return texto JSON bruto devolvido pelo modelo (validação é do chamador)
     */
    String gerarJson(String systemPrompt, String prompt, EsquemaJson esquema);

    /** Nome do modelo em uso, para rastreabilidade na resposta. */
    String modelo();

    /** Descrição mínima de um schema JSON de objeto. */
    record EsquemaJson(Map<String, Campo> campos) {

        /** Um campo do schema; {@code subcampos} só é usado em listas de objetos. */
        public record Campo(Tipo tipo, Map<String, Campo> subcampos) {

            public enum Tipo {
                TEXTO, LISTA_DE_TEXTO, LISTA_DE_OBJETOS
            }

            public static Campo texto() {
                return new Campo(Tipo.TEXTO, Map.of());
            }

            public static Campo listaDeTexto() {
                return new Campo(Tipo.LISTA_DE_TEXTO, Map.of());
            }

            public static Campo listaDeObjetos(Map<String, Campo> subcampos) {
                return new Campo(Tipo.LISTA_DE_OBJETOS, subcampos);
            }
        }
    }
}
