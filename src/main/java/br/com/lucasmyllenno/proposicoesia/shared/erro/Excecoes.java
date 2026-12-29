package br.com.lucasmyllenno.proposicoesia.shared.erro;

/**
 * Exceções de domínio, traduzidas para HTTP em {@link ApiExceptionHandler}.
 */
public final class Excecoes {

    private Excecoes() {
    }

    /** Proposição não existe na fonte (404). */
    public static class NaoEncontrada extends RuntimeException {
        public NaoEncontrada(long id) {
            super("Proposição " + id + " não encontrada na Câmara dos Deputados.");
        }
    }

    /** API da Câmara fora do ar, lenta ou respondendo erro (502). */
    public static class FonteIndisponivel extends RuntimeException {
        public FonteIndisponivel(String detalhe, Throwable causa) {
            super("Fonte de dados indisponível: " + detalhe, causa);
        }
    }

    /** GenAI indisponível, sem chave ou cota estourada (503). */
    public static class IaIndisponivel extends RuntimeException {
        public IaIndisponivel(String detalhe, Throwable causa) {
            super("Serviço de IA indisponível: " + detalhe, causa);
        }
    }

    /** A IA respondeu fora do contrato mesmo após retry (502). */
    public static class InterpretacaoInvalida extends RuntimeException {
        public InterpretacaoInvalida(String detalhe, Throwable causa) {
            super("Interpretação inválida: " + detalhe, causa);
        }
    }
}
