# API-IA-Legislativo — Arquitetura e Prompts

API em Spring Boot que consome a API de Dados Abertos da Câmara dos Deputados
e usa o Google GenAI (Gemini) para interpretar proposições legislativas
(PL, PEC, MPV, PLP...) em linguagem simples.

Princípio central: **a IA interpreta, nunca inventa**. Todo fato vem da API da
Câmara; o modelo recebe um contexto fechado e responde em JSON estruturado.
É o mesmo desenho de um RAG, com a "recuperação" feita via chamada de API.

---

## 1. Visão geral

```text
Cliente (Angular / Android / outro)
        │  REST/JSON
        ▼
┌─────────────────────────────────────────────────┐
│ Spring Boot                                     │
│                                                 │
│  Controller → Service → ┌─ CamaraClient ────────┼──► dadosabertos.camara.leg.br/api/v2
│                         ├─ InterpretacaoService ┼──► Google GenAI (Gemini)
│                         └─ Cache (Caffeine)     │
└─────────────────────────────────────────────────┘
```

Decisões de desenho:

- **Sem banco de dados no MVP.** A fonte da verdade é a API da Câmara; cache
  em memória resolve repetição. Banco entra depois, se surgir histórico de
  consultas, favoritos ou alertas.
- **DTOs próprios na borda.** A resposta da Câmara vem embrulhada em
  `{dados: [...], links: [...]}` e com campos que não interessam. O cliente
  da sua API recebe um contrato limpo e estável, mesmo se a Câmara mudar.
- **Interpretação é recurso separado.** Buscar proposição é barato e rápido;
  interpretar custa cota do Gemini e demora segundos. Endpoints distintos
  deixam o cliente decidir quando pagar esse custo.

---

## 2. Endpoints da sua API

| Método | Rota | O que faz | Usa IA? |
|---|---|---|---|
| GET | `/api/proposicoes?palavraChave=&ano=&tipo=&pagina=` | Busca proposições | Não |
| GET | `/api/proposicoes/{id}` | Detalhe: ementa, autores, temas, situação | Não |
| GET | `/api/proposicoes/{id}/interpretacao` | Explicação em linguagem simples | Sim |
| GET | `/api/proposicoes/{id}/linha-do-tempo` | Tramitações agrupadas em marcos | Sim |
| GET | `/api/proposicoes/{id}/tramitacoes` | Histórico bruto (timeline tipo commits) | Não |

Resposta da interpretação (contrato fixo, validado no servidor):

```json
{
  "proposicaoId": 2400000,
  "identificacao": "PL 1234/2026",
  "resumoSimples": "O projeto quer obrigar...",
  "oQueMudaNaPratica": ["...", "..."],
  "quemAfeta": ["...", "..."],
  "situacaoAtual": "Aguardando parecer do relator na comissão X.",
  "proximosPassosProvaveis": ["Votação na comissão", "Plenário da Câmara"],
  "pontosDeAtencao": ["A ementa não detalha prazos de adaptação."],
  "confianca": "MEDIA",
  "fontes": [
    "https://dadosabertos.camara.leg.br/api/v2/proposicoes/2400000"
  ],
  "geradoEm": "2026-12-28T02:00:00-03:00",
  "modelo": "gemini-..."
}
```

Campos que merecem explicação:

- `confianca` — o próprio modelo declara ALTA/MEDIA/BAIXA conforme a
  riqueza da ementa. Ementa vaga ⇒ confiança baixa, e o cliente pode exibir
  um aviso. Isso é honestidade de produto, não enfeite.
- `pontosDeAtencao` — o que a ementa **não** diz (prazos, custos, exceções).
  Ensina o usuário a ler criticamente em vez de confiar cegamente.
- `fontes` + `geradoEm` + `modelo` — rastreabilidade. Quem consome sabe de
  onde veio e quando foi gerado.

---

## 3. Estrutura de pacotes

```text
br.com.lucas.proposicoesia
├── ProposicoesIaApplication.java
├── config
│   ├── CamaraClientConfig.java      # WebClient com base URL e timeouts
│   ├── GenAiConfig.java             # Client do Google GenAI (chave via env)
│   └── CacheConfig.java             # Caffeine
├── camara                          # integração externa (anti-corruption layer)
│   ├── CamaraClient.java            # chamadas HTTP
│   └── dto                         # records espelhando o JSON da Câmara
│       ├── CamaraResposta.java      # {dados, links}
│       ├── ProposicaoResumoDto.java
│       ├── ProposicaoDetalheDto.java
│       ├── AutorDto.java
│       ├── TemaDto.java
│       └── TramitacaoDto.java
├── proposicao                      # domínio da sua API
│   ├── ProposicaoController.java
│   ├── ProposicaoService.java
│   └── dto                         # contrato público (records)
├── interpretacao
│   ├── InterpretacaoService.java    # monta contexto, chama GenAI, valida
│   ├── PromptBuilder.java           # prompts versionados (seção 6)
│   └── Interpretacao.java           # record do JSON estruturado
└── erro
    ├── ApiExceptionHandler.java     # @RestControllerAdvice
    └── ErroResposta.java
```

Regra de dependência: `proposicao` e `interpretacao` conhecem `camara`;
`camara` não conhece ninguém. Se um dia entrar o Senado, ele vira um pacote
`senado` irmão, e o domínio passa a falar com uma interface comum.

---

## 4. Fluxo da interpretação

```text
1. GET /api/proposicoes/{id}/interpretacao
2. Cache?  chave = id + dataHora da última tramitação
      └─ hit → devolve (custo zero)
3. Busca em paralelo (WebClient):
      GET /proposicoes/{id}            → ementa, ementaDetalhada, status
      GET /proposicoes/{id}/autores    → quem propôs
      GET /proposicoes/{id}/temas      → classificação oficial
      GET /proposicoes/{id}/tramitacoes→ histórico (usar as últimas ~15)
4. PromptBuilder monta o contexto fechado (seção 6.2)
5. GenAI com saída estruturada (JSON schema) e temperatura baixa
6. Valida o JSON contra o record Interpretacao
      └─ inválido → 1 retry com o erro no prompt; depois, 502
7. Guarda no cache e responde com fontes + metadados
```

Detalhes que evitam dor de cabeça:

- **Tramitações podem ser centenas.** Para interpretar, bastam a situação
  atual e os marcos recentes. Corte em ~15 e prefira as que mudam de órgão
  ou de situação; despacho burocrático repetido só polui o contexto.
- **Ementa detalhada nem sempre existe.** Quando faltar, o prompt avisa o
  modelo e a `confianca` tende a cair — comportamento desejado.
- **Timeouts separados**: Câmara ~5s, GenAI ~30s. E um circuit breaker
  simples (Resilience4j) para a API da Câmara fora do ar não derrubar a sua.

---

## 5. Cache e custo

| O quê | Chave | TTL sugerido |
|---|---|---|
| Busca de proposições | parâmetros normalizados | 10 min |
| Detalhe/autores/temas | id | 1 h |
| Interpretação | id + última tramitação | 7 dias |
| Linha do tempo | id + última tramitação | 7 dias |

A chave da interpretação incluir a última tramitação é o truque importante:
se a proposição andar, a interpretação velha invalida sozinha, sem você
precisar de job de limpeza. Caffeine resolve no MVP; Redis só quando houver
mais de uma instância.

---

## 6. Prompts

Três regras valem para todos:

1. **Contexto fechado** — "use somente os dados fornecidos".
2. **Neutralidade** — descrever o que o projeto propõe, sem elogiar, criticar
   ou prever aprovação. Interpretação de lei com viés destrói a confiança
   no produto (e pode virar problema de verdade).
3. **Saída estruturada** — JSON schema na chamada, não "responda em JSON"
   torcendo. O SDK do Google GenAI suporta schema de resposta; use-o e
   valide do lado do servidor mesmo assim.

Temperatura: **0.2** para interpretação (fidelidade > criatividade).

### 6.1 System prompt (fixo, versionado no código)

```text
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
```

### 6.2 Prompt de interpretação (montado por requisição)

```text
Explique a proposição abaixo para um cidadão comum.

=== DADOS (fonte: API de Dados Abertos da Câmara dos Deputados) ===
Identificação: {siglaTipo} {numero}/{ano}
Data de apresentação: {dataApresentacao}
Autores: {autores}
Temas oficiais: {temas}
Ementa: {ementa}
Ementa detalhada: {ementaDetalhada ou "não disponível"}
Situação atual: {statusProposicao.descricaoSituacao}
Órgão atual: {statusProposicao.siglaOrgao}
Último despacho: {statusProposicao.despacho}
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
```

### 6.3 Prompt da linha do tempo

```text
Abaixo está o histórico de tramitação de uma proposição, do mais antigo
para o mais recente. Agrupe os eventos burocráticos repetidos e devolva
apenas os marcos que um cidadão reconheceria como progresso ou mudança:
apresentação, distribuição a comissões, pareceres, votações, aprovações,
envio a outra Casa, sanção/veto, arquivamento.

Para cada marco: data, título curto em linguagem simples e uma frase
explicando o que aconteceu. Não invente eventos; se um período não tiver
marcos, simplesmente não o represente.

=== TRAMITAÇÕES ===
{lista: dataHora | siglaOrgao | descricaoTramitacao | despacho}
=== FIM ===
```

### 6.4 O que NÃO pedir ao modelo

- Opinião sobre mérito ("esse projeto é bom?") — fora do escopo, sempre.
- Previsão de aprovação ou de impacto econômico — especulação com cara de fato.
- Texto integral da lei — a ementa não é a lei; quem quiser o inteiro teor
  segue o `urlInteiroTeor` da fonte. Diga isso na resposta do detalhe.

---

## 7. Erros e limites

| Situação | Resposta da sua API |
|---|---|
| Proposição inexistente (404 na Câmara) | 404 com mensagem clara |
| Câmara fora do ar / timeout | 502 `fonte-indisponivel`, sem chamar a IA |
| GenAI indisponível ou cota estourada | 503, mas o detalhe sem IA continua funcionando |
| JSON da IA inválido após retry | 502 `interpretacao-invalida` (logar o payload) |
| Parâmetros inválidos | 400 com o campo problemático |

Degradação graciosa é requisito: se o Gemini cair, busca e detalhe seguem
de pé. IA é a camada de valor, não um ponto único de falha.

Segurança básica: chave do GenAI só em variável de ambiente
(`GOOGLE_API_KEY`), nunca no repositório; rate limit por IP no endpoint de
interpretação (é o que custa dinheiro); logs sem despejar prompt inteiro
em produção.

---

## 8. Testes

- **CamaraClient**: WireMock com JSON real gravado da API (fixture).
- **PromptBuilder**: teste unitário garantindo que ementa ausente vira
  "não disponível" e que tramitações são cortadas no limite.
- **InterpretacaoService**: mock do GenAI devolvendo JSON válido, inválido
  e timeout — os três caminhos da seção 7.
- **Avaliação manual**: rode 10 proposições reais variadas (PL simples, PEC,
  MPV, ementa vaga) e leia as interpretações. É aqui que você calibra
  prompt e temperatura; nenhum teste unitário substitui isso.

---

## 9. Roadmap sugerido

1. **MVP**: busca + detalhe + interpretação com cache. (É o projeto.)
2. Linha do tempo interpretada + tramitações brutas.
3. Comparar duas proposições sobre o mesmo tema ("o que muda entre elas?").
4. Alertas: usuário segue uma proposição e é avisado quando tramitar —
   aqui entra banco de dados e um job agendado.
5. Senado como segunda fonte, unificando a mesma matéria nas duas Casas.
6. RAG de verdade: indexar ementas com embeddings para busca semântica
   ("projetos sobre transporte por aplicativo") — reaproveita tudo que
   você aprendeu no mini-llm-rag.

---

## 10. Stack resumida

- Java 21 + Spring Boot 3.x (WebFlux/WebClient ou MVC + RestClient)
- `com.google.genai:google-genai` (SDK oficial, chave via `GOOGLE_API_KEY`)
- Caffeine (cache), Resilience4j (timeout/circuit breaker)
- JUnit 5 + WireMock (testes)
- springdoc-openapi (Swagger da sua API — documentação que se vende sozinha)
