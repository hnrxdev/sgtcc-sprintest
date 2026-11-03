package br.edu.uvv.sgtcc.service;

import br.edu.uvv.sgtcc.domain.Perfil;
import br.edu.uvv.sgtcc.domain.Usuario;
import br.edu.uvv.sgtcc.exception.AcessoNegadoException;
import br.edu.uvv.sgtcc.exception.AutenticacaoException;
import br.edu.uvv.sgtcc.repository.UsuarioRepository;
import org.springframework.stereotype.Service;

/** Identifica o usuário logado (enviado pelo front-end no cabeçalho X-Usuario-Id). */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public Usuario buscarLogado(Long usuarioId) {
        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new AutenticacaoException("Sessão inválida. Faça login novamente."));
    }

    public Usuario exigirPerfil(Long usuarioId, Perfil perfil) {
        Usuario usuario = buscarLogado(usuarioId);
        if (usuario.getPerfil() != perfil) {
            throw new AcessoNegadoException("Esta funcionalidade não está disponível para o seu perfil.");
        }
        return usuario;
    }
}
