# API-IA-Legislativo

API em **Spring Boot** que consome a [API de Dados Abertos da Câmara dos
Deputados](https://dadosabertos.camara.leg.br) e usa o **Google GenAI
(Gemini)** para interpretar proposições legislativas (PL, PEC, MPV...) em
linguagem simples.

A IA interpreta, nunca inventa: todo fato vem da fonte oficial, o modelo
recebe um contexto fechado e responde em JSON estruturado, com fontes,
confiança declarada e pontos de atenção. O desenho completo está em
[ARQUITETURA.md](ARQUITETURA.md).

## Endpoints

| Método | Rota | Usa IA? |
|---|---|---|
| GET | `/api/proposicoes?palavraChave=&ano=&tipo=` | Não |
| GET | `/api/proposicoes/{id}` | Não |
| GET | `/api/proposicoes/{id}/tramitacoes` | Não |
| GET | `/api/proposicoes/{id}/interpretacao` | Sim |
| GET | `/api/proposicoes/{id}/linha-do-tempo` | Sim |

Documentação interativa em `/swagger-ui.html` com a aplicação no ar.

## Como rodar

Requisitos: Java 21+ e Maven (ou use o wrapper da sua IDE).

```bash
export GOOGLE_API_KEY="sua-chave-do-google-ai-studio"
mvn spring-boot:run
```

Sem a chave, a aplicação sobe normalmente: busca e detalhe funcionam, e os
endpoints de IA respondem `503 ia-indisponivel`.

Variáveis opcionais: `GENAI_MODELO` (padrão `gemini-3.8-flash`),
`GENAI_TEMPERATURA` (padrão `0.2`), `CAMARA_BASE_URL`, `PORT`.

## Testes

```bash
mvn test
```

## Arquitetura em uma frase

Monólito modular em camadas técnicas (`controller`, `service`, `config`,
`shared`, `domain`), com as integrações externas isoladas atrás de
interfaces no `domain` (`FonteProposicoes`, `InterpretadorIA`) —
complexidade proporcional ao problema, evolução por adição de módulos.
