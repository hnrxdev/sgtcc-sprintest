// Cliente HTTP do SGTCC. Envia o id do usuário logado no cabeçalho X-Usuario-Id
// (simplificação da sprint 3 — ver README) e converte erros da API em exceções legíveis.

const CHAVE_SESSAO = 'sgtcc.usuario'

export function lerSessao() {
  try {
    const bruto = localStorage.getItem(CHAVE_SESSAO)
    return bruto ? JSON.parse(bruto) : null
  } catch {
    return null
  }
}

export function gravarSessao(usuario) {
  try {
    if (usuario) localStorage.setItem(CHAVE_SESSAO, JSON.stringify(usuario))
    else localStorage.removeItem(CHAVE_SESSAO)
  } catch {
    // navegação privada / armazenamento bloqueado: a sessão fica só em memória
  }
}

export class ErroApi extends Error {
  constructor(status, mensagem, campos = {}) {
    super(mensagem)
    this.status = status
    this.campos = campos
  }
}

let aoExpirarSessao = () => {}
export function definirAoExpirarSessao(callback) {
  aoExpirarSessao = callback
}

async function requisitar(caminho, { method = 'GET', body, form, resposta = 'json' } = {}) {
  const headers = {}
  const usuario = lerSessao()
  if (usuario) headers['X-Usuario-Id'] = String(usuario.id)

  let corpo
  if (form) {
    corpo = form // FormData: o navegador define o Content-Type com o boundary
  } else if (body !== undefined) {
    headers['Content-Type'] = 'application/json'
    corpo = JSON.stringify(body)
  }

  let res
  try {
    res = await fetch(`/api${caminho}`, { method, headers, body: corpo })
  } catch {
    throw new ErroApi(0, 'Não foi possível conectar ao servidor. Verifique se o back-end está rodando.')
  }

  if (!res.ok) {
    let dados = {}
    try {
      dados = await res.json()
    } catch {
      // resposta sem corpo JSON
    }
    if (res.status === 401 && usuario) aoExpirarSessao()
    throw new ErroApi(res.status, dados.mensagem || `Erro ${res.status}`, dados.campos || {})
  }

  if (res.status === 204) return null
  if (resposta === 'blob') return res.blob()
  return res.json()
}

export const api = {
  get: (caminho) => requisitar(caminho),
  post: (caminho, body) => requisitar(caminho, { method: 'POST', body }),
  patch: (caminho, body) => requisitar(caminho, { method: 'PATCH', body }),
  put: (caminho, body) => requisitar(caminho, { method: 'PUT', body }),
  enviarArquivo: (caminho, campos) => {
    const form = new FormData()
    Object.entries(campos).forEach(([chave, valor]) => {
      if (valor !== undefined && valor !== null && valor !== '') form.append(chave, valor)
    })
    return requisitar(caminho, { method: 'POST', form })
  },
  /** Baixa um arquivo autenticado e dispara o "salvar como" do navegador. */
  baixar: async (caminho, nomeArquivo) => {
    const blob = await requisitar(caminho, { resposta: 'blob' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = nomeArquivo || 'arquivo'
    document.body.appendChild(link)
    link.click()
    link.remove()
    setTimeout(() => URL.revokeObjectURL(url), 1000)
  },
}
