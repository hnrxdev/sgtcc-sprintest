import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { ROTA_INICIAL, useAuth } from '../auth.jsx'

export function FundoLogin({ children, classe = '' }) {
  return (
    <div className={`login ${classe}`}>
      <div className="login__forma login__forma--1" />
      <div className="login__forma login__forma--2" />
      <div className="login__forma login__forma--3" />
      <div className="login__forma login__forma--4" />
      <div className="login__forma login__forma--5" />
      <div className="login__caixa">
        <img className="login__logo" src="/logo.png" alt="SGTCC - Sistema de Gerenciamento de TCC" />
        {children}
      </div>
    </div>
  )
}

export default function Login() {
  const { entrar } = useAuth()
  const navigate = useNavigate()
  const [matricula, setMatricula] = useState('')
  const [senha, setSenha] = useState('')
  const [erro, setErro] = useState('')
  const [enviando, setEnviando] = useState(false)

  async function aoEnviar(e) {
    e.preventDefault()
    setErro('')
    setEnviando(true)
    try {
      const usuario = await entrar(matricula.trim(), senha)
      navigate(ROTA_INICIAL[usuario.perfil], { replace: true })
    } catch (falha) {
      setErro(falha.message)
      setEnviando(false)
    }
  }

  return (
    <FundoLogin>
      <form className="login__card formulario" onSubmit={aoEnviar} noValidate>
        <h2 className="login__titulo">Bem-vindo ao SGTCC</h2>

        <label className="campo">
          <span className="campo__rotulo">Matrícula</span>
          <input
            className={`entrada ${erro ? 'entrada--erro' : ''}`}
            value={matricula}
            onChange={(e) => setMatricula(e.target.value)}
            autoComplete="username"
            autoFocus
            required
          />
        </label>

        <label className="campo">
          <span className="campo__rotulo">Senha</span>
          <input
            className={`entrada ${erro ? 'entrada--erro' : ''}`}
            type="password"
            value={senha}
            onChange={(e) => setSenha(e.target.value)}
            autoComplete="current-password"
            required
          />
        </label>

        {erro && <div className="aviso aviso--perigo">{erro}</div>}

        <div className="login__botoes">
          <button className="btn btn--primario" type="submit" disabled={enviando || !matricula || !senha}>
            {enviando ? <span className="spinner spinner--pequeno" /> : 'Entrar'}
          </button>
          <Link className="btn btn--contorno" to="/cadastro">
            Cadastrar
          </Link>
        </div>

        <p className="login__dica">
          Dados de exemplo (senha <code>123456</code>): aluno <code>202310001</code> · orientador <code>prof001</code> ·
          avaliador <code>aval001</code>
        </p>
      </form>
    </FundoLogin>
  )
}
