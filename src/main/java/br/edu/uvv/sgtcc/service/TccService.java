package br.edu.uvv.sgtcc.service;

import br.edu.uvv.sgtcc.domain.Perfil;
import br.edu.uvv.sgtcc.domain.Tcc;
import br.edu.uvv.sgtcc.domain.Usuario;
import br.edu.uvv.sgtcc.dto.HistoricoDTO;
import br.edu.uvv.sgtcc.dto.TccDetalheDTO;
import br.edu.uvv.sgtcc.dto.TccResumoDTO;
import br.edu.uvv.sgtcc.exception.AcessoNegadoException;
import br.edu.uvv.sgtcc.exception.RecursoNaoEncontradoException;
import br.edu.uvv.sgtcc.repository.TccRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
public class TccService {

    private final TccRepository tccRepository;
    private final UsuarioService usuarioService;
    private final Clock clock;

    public TccService(TccRepository tccRepository, UsuarioService usuarioService, Clock clock) {
        this.tccRepository = tccRepository;
        this.usuarioService = usuarioService;
        this.clock = clock;
    }

    /** Dashboard do aluno: o TCC dele, com entregas e versão final. */
    @Transactional(readOnly = true)
    public TccDetalheDTO buscarTccDoAluno(Long usuarioId) {
        usuarioService.exigirPerfil(usuarioId, Perfil.ALUNO);
        Tcc tcc = tccRepository.findFirstByAlunoIdOrderByIdDesc(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Você ainda não possui um TCC cadastrado. Procure o seu professor orientador."));
        return TccDetalheDTO.de(tcc, hoje(), true);
    }

    @Transactional(readOnly = true)
    public TccDetalheDTO buscarDetalhe(Long tccId, Long usuarioId) {
        Usuario usuario = usuarioService.buscarLogado(usuarioId);
        Tcc tcc = buscarComAcesso(tccId, usuario);
        return TccDetalheDTO.de(tcc, hoje(), tcc.pertenceAoAluno(usuarioId));
    }

    /** US02 — lista de orientandos, porta de entrada do professor (filtros e destaques ficam na tela). */
    @Transactional(readOnly = true)
    public List<TccResumoDTO> listarOrientandos(Long usuarioId) {
        usuarioService.exigirPerfil(usuarioId, Perfil.ORIENTADOR);
        LocalDate hoje = hoje();
        return tccRepository.listarPorOrientador(usuarioId).stream()
                .map(tcc -> TccResumoDTO.de(tcc, hoje))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<HistoricoDTO> historico(Long tccId, Long usuarioId) {
        Tcc tcc = buscarComAcesso(tccId, usuarioService.buscarLogado(usuarioId));
        return tcc.getHistorico().stream().map(HistoricoDTO::de).toList();
    }

    /**
     * Regra de acesso: o aluno dono do TCC, o orientador atual e os avaliadores
     * da banca (depois do encaminhamento) podem consultar o TCC.
     */
    Tcc buscarComAcesso(Long tccId, Usuario usuario) {
        Tcc tcc = buscar(tccId);
        boolean permitido = tcc.pertenceAoAluno(usuario.getId())
                || tcc.orientadoPor(usuario.getId())
                || tcc.avaliadoPor(usuario.getId());
        if (!permitido) {
            throw new AcessoNegadoException("Você não tem acesso a este TCC.");
        }
        return tcc;
    }

    Tcc buscar(Long tccId) {
        return tccRepository.findById(tccId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("TCC não encontrado."));
    }

    private LocalDate hoje() {
        return LocalDate.now(clock);
    }
}
