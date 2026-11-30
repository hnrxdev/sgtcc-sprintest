// Formatação de datas e rótulos de status usados em todas as telas.

/** "2026-10-30" (LocalDate) → Date local, sem deslocamento de fuso. */
function paraData(valor) {
  if (!valor) return null
  if (/^\d{4}-\d{2}-\d{2}$/.test(valor)) {
    const [a, m, d] = valor.split('-').map(Number)
    return new Date(a, m - 1, d)
  }
  return new Date(valor) // LocalDateTime "2026-10-30T14:00:00" é interpretado como horário local
}

export function data(valor) {
  const d = paraData(valor)
  return d ? d.toLocaleDateString('pt-BR') : '—'
}

export function dataHora(valor) {
  const d = paraData(valor)
  if (!d) return '—'
  return `${d.toLocaleDateString('pt-BR')} às ${d.toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' })}`
}

export function relativo(valor) {
  const d = paraData(valor)
  if (!d) return ''
  const dias = Math.round((startOfDay(d) - startOfDay(new Date())) / 86400000)
  if (dias === 0) return 'hoje'
  if (dias === -1) return 'ontem'
  if (dias === 1) return 'amanhã'
  return dias < 0 ? `há ${-dias} dias` : `em ${dias} dias`
}

function startOfDay(d) {
  return new Date(d.getFullYear(), d.getMonth(), d.getDate())
}

export function tamanho(bytes) {
  if (bytes == null) return ''
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(0)} KB`
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`
}

export function iniciais(nome = '') {
  const partes = nome.replace(/^(Dr\.|Dra\.|Prof\.|Profa\.)\s*/gi, '').trim().split(/\s+/)
  return ((partes[0]?.[0] || '') + (partes.length > 1 ? partes[partes.length - 1][0] : '')).toUpperCase()
}

/** Rótulo e tom (cor) de cada status, usados pelo componente StatusBadge. */
export const STATUS = {
  // Entrega
  PENDENTE: { rotulo: 'Pendente', tom: 'neutro' },
  EM_REVISAO: { rotulo: 'Em revisão', tom: 'alerta' },
  CORRECAO_SOLICITADA: { rotulo: 'Correção solicitada', tom: 'perigo' },
  CONCLUIDA: { rotulo: 'Concluída', tom: 'sucesso' },
  // TCC
  EM_ANDAMENTO: { rotulo: 'Em andamento', tom: 'amarelo' },
  CONCLUIDO: { rotulo: 'Concluído', tom: 'sucesso' },
  REPROVADO: { rotulo: 'Reprovado', tom: 'perigo' },
  // Versão final
  AGUARDANDO_ENVIO: { rotulo: 'Aguardando envio', tom: 'amarelo' },
  ENVIADA_AO_ORIENTADOR: { rotulo: 'Com o orientador', tom: 'info' },
  ENCAMINHADA_BANCA: { rotulo: 'Encaminhada à banca', tom: 'sucesso' },
  // Revisão
  APROVADO: { rotulo: 'Aprovado', tom: 'sucesso' },
  CORRECAO_NECESSARIA: { rotulo: 'Correção necessária', tom: 'perigo' },
  // Sprint 7 — convite da banca (PENDENTE reaproveita o rótulo da entrega)
  ACEITO: { rotulo: 'Aceito', tom: 'sucesso' },
  RECUSADO: { rotulo: 'Recusado', tom: 'perigo' },
  CANCELADO: { rotulo: 'Cancelado', tom: 'neutro' },
  // Sprint 7 — avaliação de cada membro da banca
  AGUARDANDO: { rotulo: 'Aguardando avaliação', tom: 'neutro' },
  REGISTRADA: { rotulo: 'Avaliação em aberto', tom: 'alerta' },
  ENCERRADA: { rotulo: 'Avaliação encerrada', tom: 'sucesso' },
}

/** Nota da banca no formato brasileiro: 8.5 → "8,5". */
export function nota(valor) {
  if (valor == null) return '—'
  return Number(valor).toLocaleString('pt-BR', { minimumFractionDigits: 1, maximumFractionDigits: 2 })
}
