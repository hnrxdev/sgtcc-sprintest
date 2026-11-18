package br.edu.uvv.sgtcc.service;

import br.edu.uvv.sgtcc.domain.Aluno;
import br.edu.uvv.sgtcc.dto.CadastroAlunoRequest;
import br.edu.uvv.sgtcc.dto.LoginRequest;
import br.edu.uvv.sgtcc.dto.UsuarioDTO;
import br.edu.uvv.sgtcc.exception.AutenticacaoException;
import br.edu.uvv.sgtcc.exception.RegraNegocioException;
import br.edu.uvv.sgtcc.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AutenticacaoService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public AutenticacaoService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public UsuarioDTO login(LoginRequest request) {
        return usuarioRepository.findByMatricula(request.matricula().trim())
                .filter(usuario -> passwordEncoder.matches(request.senha(), usuario.getSenhaHash()))
                .map(UsuarioDTO::de)
                .orElseThrow(() -> new AutenticacaoException("Matrícula ou senha incorretos."));
    }

    @Transactional
    public UsuarioDTO cadastrarAluno(CadastroAlunoRequest request) {
        String matricula = request.matricula().trim();
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (usuarioRepository.existsByMatricula(matricula)) {
            throw new RegraNegocioException("Já existe um usuário com esta matrícula.");
        }
        if (usuarioRepository.existsByEmail(email)) {
            throw new RegraNegocioException("Já existe um usuário com este e-mail.");
        }
        Aluno aluno = new Aluno(request.nome().trim(), email, matricula, passwordEncoder.encode(request.senha()),
                request.curso().trim(), request.cpf(), request.dataNascimento());
        return UsuarioDTO.de(usuarioRepository.save(aluno));
    }
}
