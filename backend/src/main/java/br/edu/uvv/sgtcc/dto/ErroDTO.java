package br.edu.uvv.sgtcc.dto;

import java.time.LocalDateTime;
import java.util.Map;

public record ErroDTO(int status, String mensagem, Map<String, String> campos, LocalDateTime timestamp) {

    public static ErroDTO de(int status, String mensagem) {
        return new ErroDTO(status, mensagem, Map.of(), LocalDateTime.now());
    }
}
