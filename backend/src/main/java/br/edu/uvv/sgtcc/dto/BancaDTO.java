package br.edu.uvv.sgtcc.dto;

import br.edu.uvv.sgtcc.domain.AvaliacaoBanca;
import br.edu.uvv.sgtcc.domain.ConviteBanca;
import br.edu.uvv.sgtcc.domain.ProfessorAvaliador;
import br.edu.uvv.sgtcc.domain.SituacaoConvite;
import br.edu.uvv.sgtcc.domain.SituacaoTcc;
import br.edu.uvv.sgtcc.domain.SituacaoVersaoFinal;
import br.edu.uvv.sgtcc.domain.Tcc;
import br.edu.uvv.sgtcc.domain.Usuario;
import br.edu.uvv.sgtcc.domain.VersaoFinal;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Sprint 7 — a banca de um TCC vista pelo usuário logado (orientador, membro ou convidado).
 * meuPapel: ORIENTADOR, MEMBRO (aceitou o convite) ou CONVIDADO (convite pendente).
 */
public record BancaDTO(
        Long tccId,
        String tema,
        String aluno,
        String curso,
        String orientador,
        SituacaoTcc situacaoTcc,
        SituacaoVersaoFinal situacaoVersaoFinal,
        String nomeArquivo,
        LocalDateTime dataEncaminhamento,
        String observacoesOrientador,
        String meuPapel,
        ConviteBancaDTO meuConvite,
        boolean podeConvidar,
        boolean podeAvaliar,
        List<MembroBancaDTO> membros,
        List<ConviteBancaDTO> convites,
        AvaliacaoBancaDTO minhaAvaliacao,
        boolean avaliacaoConcluida,
        BigDecimal media) {

    public static BancaDTO de(Tcc tcc, Usuario usuario) {
        Long eu = usuario.getId();
        boolean souOrientador = tcc.orientadoPor(eu);
        boolean souMembro = tcc.membroDaBanca(eu);
        Optional<ConviteBanca> meuConvite = tcc.conviteDe(eu);
        String meuPapel = souOrientador ? "ORIENTADOR" : souMembro ? "MEMBRO" : "CONVIDADO";
        boolean emAndamento = tcc.isEmAndamento();
        boolean encaminhada = tcc.getSituacaoVersaoFinal() == SituacaoVersaoFinal.ENCAMINHADA_BANCA;

        List<MembroBancaDTO> membros = new ArrayList<>();
        membros.add(membro(tcc, tcc.getOrientador(), null, "ORIENTADOR", eu, souOrientador));
        for (ProfessorAvaliador avaliador : tcc.getMembrosBanca()) {
            membros.add(membro(tcc, avaliador, avaliador.getInstituicao(), "AVALIADOR", eu, souOrientador));
        }

        List<ConviteBancaDTO> convites = tcc.getConvites().stream()
                .filter(c -> c.getSituacao() != SituacaoConvite.CANCELADO)
                .map(ConviteBancaDTO::de)
                .toList();

        VersaoFinal versao = tcc.getVersaoFinal();
        boolean podeVerArquivo = encaminhada && (souOrientador || tcc.avaliadoPor(eu));
        return new BancaDTO(tcc.getId(), tcc.getTema(), tcc.getAluno().getNome(), tcc.getAluno().getCurso(),
                tcc.getOrientador().getNome(), tcc.getSituacao(), tcc.getSituacaoVersaoFinal(),
                podeVerArquivo ? versao.getArquivo().getNomeOriginal() : null,
                versao != null ? versao.getDataEncaminhamento() : null,
                encaminhada && (souOrientador || souMembro) ? versao.getObservacoesOrientador() : null,
                meuPapel,
                meuConvite.map(ConviteBancaDTO::de).orElse(null),
                emAndamento && tcc.podeConvidarParaBanca(eu),
                emAndamento && encaminhada && tcc.podeAvaliar(eu),
                membros,
                convites,
                tcc.avaliacaoDe(eu).map(AvaliacaoBancaDTO::de).orElse(null),
                tcc.isAvaliacaoDaBancaConcluida(),
                souOrientador ? tcc.getMediaDaBanca().orElse(null) : null);
    }

    private static MembroBancaDTO membro(Tcc tcc, Usuario pessoa, String instituicao, String papel, Long eu,
                                         boolean souOrientador) {
        Optional<AvaliacaoBanca> avaliacao = tcc.avaliacaoDe(pessoa.getId());
        String situacao = avaliacao.map(a -> a.isEncerrada() ? "ENCERRADA" : "REGISTRADA").orElse("AGUARDANDO");
        boolean visivel = avaliacao.isPresent()
                && (pessoa.mesmoUsuario(eu) || souOrientador && avaliacao.get().isEncerrada());
        return new MembroBancaDTO(pessoa.getId(), pessoa.getNome(), instituicao, papel, situacao,
                visivel ? avaliacao.get().getNota() : null,
                visivel ? avaliacao.get().getMensagem() : null,
                avaliacao.map(AvaliacaoBanca::getDataEncerramento).orElse(null));
    }
}
