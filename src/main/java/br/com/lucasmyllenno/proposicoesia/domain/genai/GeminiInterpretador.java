package br.com.lucasmyllenno.proposicoesia.domain.genai;

import br.com.lucasmyllenno.proposicoesia.domain.InterpretadorIA;
import br.com.lucasmyllenno.proposicoesia.config.AppProperties;
import br.com.lucasmyllenno.proposicoesia.shared.erro.Excecoes;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.genai.Client;
import com.google.genai.types.Content;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.Part;
import com.google.genai.types.Schema;
import com.google.genai.types.Type;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Implementação do {@link InterpretadorIA} com o SDK oficial do Google GenAI.
 *
 * <p>A chave vem de GOOGLE_API_KEY (nunca do código). Sem chave, a aplicação
 * sobe normalmente e só os endpoints de IA respondem 503 — busca e detalhe
 * continuam funcionando.</p>
 */
@Component
public class GeminiInterpretador implements InterpretadorIA {

    private final AppProperties.GenAi props;
    private final Client client; // null quando não há chave configurada

    public GeminiInterpretador(AppProperties.GenAi props) {
        this.props = props;
        this.client = props.apiKey() == null || props.apiKey().isBlank()
                ? null
                : Client.builder().apiKey(props.apiKey()).build();
    }

    @Override
    public String gerarJson(String systemPrompt, String prompt, EsquemaJson esquema) {
        if (client == null) {
            throw new Excecoes.IaIndisponivel(
                    "GOOGLE_API_KEY não configurada. Exporte a variável e reinicie.", null);
        }
        GenerateContentConfig config = GenerateContentConfig.builder()
                .systemInstruction(Content.fromParts(Part.fromText(systemPrompt)))
                .temperature(props.temperatura())
                .responseMimeType("application/json")
                .responseSchema(paraSchema(esquema.campos()))
                .build();
        try {
            GenerateContentResponse resposta = client.models.generateContent(props.modelo(), prompt, config);
            String texto = resposta.text();
            if (texto == null || texto.isBlank()) {
                throw new Excecoes.IaIndisponivel("modelo devolveu resposta vazia", null);
            }
            return texto;
        } catch (Excecoes.IaIndisponivel e) {
            throw e;
        } catch (RuntimeException e) {
            throw new Excecoes.IaIndisponivel(e.getMessage(), e);
        }
    }

    @Override
    public String modelo() {
        return props.modelo();
    }

    /** Converte o schema mínimo do domínio para o Schema do SDK. */
    private Schema paraSchema(Map<String, EsquemaJson.Campo> campos) {
        ImmutableMap.Builder<String, Schema> propriedades = ImmutableMap.builder();
        campos.forEach((nome, campo) -> propriedades.put(nome, paraSchemaCampo(campo)));
        return Schema.builder()
                .type(Type.Known.OBJECT)
                .properties(propriedades.build())
                .required(ImmutableList.copyOf(campos.keySet()))
                .build();
    }

    private Schema paraSchemaCampo(EsquemaJson.Campo campo) {
        return switch (campo.tipo()) {
            case TEXTO -> Schema.builder().type(Type.Known.STRING).build();
            case LISTA_DE_TEXTO -> Schema.builder()
                    .type(Type.Known.ARRAY)
                    .items(Schema.builder().type(Type.Known.STRING).build())
                    .build();
            case LISTA_DE_OBJETOS -> Schema.builder()
                    .type(Type.Known.ARRAY)
                    .items(paraSchema(campo.subcampos()))
                    .build();
        };
    }
}
