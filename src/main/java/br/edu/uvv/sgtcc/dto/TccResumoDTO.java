package br.edu.uvv.sgtcc.dto;

import br.edu.uvv.sgtcc.domain.Entrega;
import br.edu.uvv.sgtcc.domain.SituacaoEntrega;
import br.edu.uvv.sgtcc.domain.SituacaoTcc;
import br.edu.uvv.sgtcc.domain.SituacaoVersaoFinal;
import br.edu.uvv.sgtcc.domain.Tcc;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Cartão da lista "Meus orientandos" do professor (US02). */
public record TccResumoDTO(
        Long id,
        String tema,
        SituacaoTcc situacao,
        UsuarioDTO aluno,
        int totalEntregas,
        int entregasConcluidas,
        int entregasAguardandoRevisao,
        String proximaEntrega,
        LocalDate proximoPrazo,
        SituacaoVersaoFinal situacaoVersaoFinal,
        LocalDate dataInicio,
        int entregasAtrasadas,
        boolean comPendencias) {

    /**
     * @param hoje usado para contar as entregas atrasadas (Sprint 5 — US02)
     */
    public static TccResumoDTO de(Tcc tcc, LocalDate hoje) {
        List<Entrega> entregas = tcc.getEntregas();
        int concluidas = contar(entregas, SituacaoEntrega.CONCLUIDA);
        int emRevisao = contar(entregas, SituacaoEntrega.EM_REVISAO);
        int atrasadas = (int) entregas.stream().filter(entrega -> entrega.isAtrasada(hoje)).count();
        // "pendência" = algo esperando uma ação do orientador
        boolean comPendencias = tcc.isEmAndamento()
                && (emRevisao > 0 || tcc.getSituacaoVersaoFinal() == SituacaoVersaoFinal.ENVIADA_AO_ORIENTADOR);
        Optional<Entrega> proxima = entregas.stream()
                .filter(entrega -> entrega.getSituacao().permiteEnvio())
                .findFirst(); // a lista já vem ordenada por prazo
        return new TccResumoDTO(tcc.getId(), tcc.getTema(), tcc.getSituacao(), UsuarioDTO.de(tcc.getAluno()),
                entregas.size(), concluidas, emRevisao,
                proxima.map(Entrega::getTitulo).orElse(null),
                proxima.map(Entrega::getPrazo).orElse(null),
                tcc.getSituacaoVersaoFinal(),
                tcc.getDataInicio(),
                atrasadas,
                comPendencias);
    }

    private static int contar(List<Entrega> entregas, SituacaoEntrega situacao) {
        return (int) entregas.stream().filter(entrega -> entrega.getSituacao() == situacao).count();
    }
}
