package br.edu.uvv.sgtcc.repository;

import br.edu.uvv.sgtcc.domain.Notificacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {

    List<Notificacao> findTop30ByDestinatarioIdOrderByDataHoraDescIdDesc(Long destinatarioId);

    List<Notificacao> findByDestinatarioIdAndLidaFalse(Long destinatarioId);
}
