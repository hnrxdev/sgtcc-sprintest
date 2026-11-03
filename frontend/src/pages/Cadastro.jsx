import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api } from '../api.js'
import { useToast } from '../components/Toast.jsx'
import { FundoLogin } from './Login.jsx'

const VAZIO = { nome: '', dataNascimento: '', matricula: '', cpf: '', curso: 'Ciência da Computação', email: '', senha: '' }

export default function Cadastro() {
  const navigate = useNavigate()
  const toast = useToast()
  const [form, setForm] = useState(VAZIO)
  const [erros, setErros] = useState({})
  const [erroGeral, setErroGeral] = useState('')
  const [enviando, setEnviando] = useState(false)

  const alterar = (campo) => (e) => setForm({ ...form, [campo]: e.target.value })

  async function aoEnviar(e) {
    e.preventDefault()
    setEnviando(true)
    setErros({})
    setErroGeral('')
    try {
      await api.post('/auth/cadastro', { ...form, dataNascimento: form.dataNascimento || null })
      toast('Cadastro realizado! Entre com sua matrícula e senha.')
      navigate('/login')
    } catch (falha) {
      setErros(falha.campos || {})
      setErroGeral(falha.message)
      setEnviando(false)
    }
  }

  const campo = (nome, rotulo, props = {}) => (
    <label className="campo">
      <span className="campo__rotulo">{rotulo}</span>
      <input className={`entrada ${erros[nome] ? 'entrada--erro' : ''}`} value={form[nome]} onChange={alterar(nome)} {...props} />
      {erros[nome] && <span className="campo__erro">{erros[nome]}</span>}
    </label>
  )

  return (
    <FundoLogin classe="cadastro">
      <form className="login__card formulario" onSubmit={aoEnviar} noValidate>
        <h2 className="login__titulo">Cadastrar novo aluno</h2>
        <div className="formulario__linha">
          {campo('nome', 'Nome completo', { autoComplete: 'name' })}
          {campo('dataNascimento', 'Data de nascimento', { type: 'date' })}
        </div>
        <div className="formulario__linha">
          {campo('matricula', 'Matrícula')}
          {campo('cpf', 'CPF', { placeholder: '000.000.000-00' })}
        </div>
        <div className="formulario__linha">
          {campo('curso', 'Curso')}
          {campo('email', 'E-mail acadêmico', { type: 'email', autoComplete: 'email' })}
        </div>
        {campo('senha', 'Senha', { type: 'password', autoComplete: 'new-password' })}

        {erroGeral && Object.keys(erros).length === 0 && <div className="aviso aviso--perigo">{erroGeral}</div>}

        <button className="btn btn--primario btn--bloco" type="submit" disabled={enviando} style={{ height: 46 }}>
          {enviando ? <span className="spinner spinner--pequeno" /> : 'Finalizar cadastro'}
        </button>
        <p className="login__voltar">
          Já tem uma conta? <Link to="/login">Voltar para o login</Link>
        </p>
      </form>
    </FundoLogin>
  )
}
