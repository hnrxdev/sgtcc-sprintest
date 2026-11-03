import { STATUS } from '../format.js'

export default function StatusBadge({ status, grande = false }) {
  const info = STATUS[status] || { rotulo: status, tom: 'neutro' }
  return <span className={`badge badge--${info.tom} ${grande ? 'badge--grande' : ''}`}>{info.rotulo}</span>
}
