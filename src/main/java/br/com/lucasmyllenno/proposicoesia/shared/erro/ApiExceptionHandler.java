package br.com.lucasmyllenno.proposicoesia.shared.erro;

import java.time.OffsetDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Traduz exceções de domínio para respostas HTTP com corpo padronizado.
 * Degradação graciosa: se a IA cair, busca e detalhe seguem funcionando.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /** Corpo de erro devolvido ao cliente. */
    public record ErroResposta(String codigo, String mensagem, OffsetDateTime instante) {
    }

    @ExceptionHandler(Excecoes.NaoEncontrada.class)
    ResponseEntity<ErroResposta> naoEncontrada(Excecoes.NaoEncontrada e) {
        return responder(HttpStatus.NOT_FOUND, "nao-encontrada", e.getMessage());
    }

    @ExceptionHandler(Excecoes.FonteIndisponivel.class)
    ResponseEntity<ErroResposta> fonteIndisponivel(Excecoes.FonteIndisponivel e) {
        log.warn("Fonte indisponível", e);
        return responder(HttpStatus.BAD_GATEWAY, "fonte-indisponivel", e.getMessage());
    }

    @ExceptionHandler(Excecoes.IaIndisponivel.class)
    ResponseEntity<ErroResposta> iaIndisponivel(Excecoes.IaIndisponivel e) {
        log.warn("IA indisponível", e);
        return responder(HttpStatus.SERVICE_UNAVAILABLE, "ia-indisponivel", e.getMessage());
    }

    @ExceptionHandler(Excecoes.InterpretacaoInvalida.class)
    ResponseEntity<ErroResposta> interpretacaoInvalida(Excecoes.InterpretacaoInvalida e) {
        log.error("Interpretação inválida", e);
        return responder(HttpStatus.BAD_GATEWAY, "interpretacao-invalida", e.getMessage());
    }

    private ResponseEntity<ErroResposta> responder(HttpStatus status, String codigo, String mensagem) {
        return ResponseEntity.status(status)
                .body(new ErroResposta(codigo, mensagem, OffsetDateTime.now()));
    }
}
