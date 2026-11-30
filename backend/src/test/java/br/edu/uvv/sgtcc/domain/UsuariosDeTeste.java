package br.edu.uvv.sgtcc.domain;

import java.lang.reflect.Field;

/** Nos testes de domínio não há banco; este auxiliar define o id que o JPA geraria. */
final class UsuariosDeTeste {

    private UsuariosDeTeste() {
    }

    static <T extends Usuario> T comId(T usuario, long id) {
        try {
            Field campo = Usuario.class.getDeclaredField("id");
            campo.setAccessible(true);
            campo.set(usuario, id);
            return usuario;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
