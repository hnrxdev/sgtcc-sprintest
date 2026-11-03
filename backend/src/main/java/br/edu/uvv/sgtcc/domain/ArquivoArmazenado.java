package br.edu.uvv.sgtcc.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * Objeto de valor (embutido na tabela de quem o usa) com os dados de um arquivo
 * enviado. O conteúdo em si fica no disco, na pasta de uploads.
 */
@Embeddable
public class ArquivoArmazenado {

    @Column(name = "arquivo_nome_original")
    private String nomeOriginal;

    @Column(name = "arquivo_nome_armazenado")
    private String nomeArmazenado;

    @Column(name = "arquivo_tipo_conteudo")
    private String tipoConteudo;

    @Column(name = "arquivo_tamanho_bytes")
    private Long tamanhoBytes;

    protected ArquivoArmazenado() {
    }

    public ArquivoArmazenado(String nomeOriginal, String nomeArmazenado, String tipoConteudo, long tamanhoBytes) {
        this.nomeOriginal = nomeOriginal;
        this.nomeArmazenado = nomeArmazenado;
        this.tipoConteudo = tipoConteudo;
        this.tamanhoBytes = tamanhoBytes;
    }

    public String getNomeOriginal() {
        return nomeOriginal;
    }

    public String getNomeArmazenado() {
        return nomeArmazenado;
    }

    public String getTipoConteudo() {
        return tipoConteudo;
    }

    public Long getTamanhoBytes() {
        return tamanhoBytes;
    }
}
