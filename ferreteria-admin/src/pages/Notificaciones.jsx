import { useCallback, useEffect, useState } from 'react'
import { Bell, Mail, RefreshCw, Send } from 'lucide-react'
import { notificacionesService } from '../services/comercial'
import { errorMessage, fechaHora, limpiar } from '../utils/format'
import { useToast } from '../components/ui/Toast'
import PageHeader from '../components/ui/PageHeader'
import Spinner, { Aviso, Vacio } from '../components/ui/Spinner'
import Badge from '../components/ui/Badge'

const ESTADOS = {
  ENVIADO: ['exito', 'Enviada por correo'],
  SIMULADO: ['acento', 'Registrada'],
  ERROR: ['peligro', 'Con error'],
  PENDIENTE: ['aviso', 'Pendiente'],
}

const NIVELES = {
  INFO: ['gris', 'Info'],
  ADVERTENCIA: ['aviso', 'Advertencia'],
  ALERTA: ['aviso', 'Alerta'],
  CRITICO: ['peligro', 'Crítico'],
}

/** Centro de alertas y notificaciones operativas (microservicio Spring Boot :8082). */
export default function Notificaciones() {
  const toast = useToast()
  const [salud, setSalud] = useState(null)
  const [resumen, setResumen] = useState(null)
  const [lista, setLista] = useState(null)
  const [cargando, setCargando] = useState(true)
  const [offline, setOffline] = useState(false)
  const [filtros, setFiltros] = useState({ estado: '', nivel: '', page: 0 })
  const [aviso, setAviso] = useState({ titulo: '', destinatario: '', mensaje: '', nivel: 'INFO' })
  const [enviando, setEnviando] = useState(false)

  const cargar = useCallback(async () => {
    setCargando(true)
    try {
      const [s, r, l] = await Promise.all([
        notificacionesService.salud(),
        notificacionesService.resumen(7),
        notificacionesService.listar(limpiar({ ...filtros, size: 20 })),
      ])
      setSalud(s)
      setResumen(r)
      setLista(l)
      setOffline(false)
    } catch (e) {
      setOffline(true)
      if (e.response) toast(errorMessage(e), 'error')
    } finally {
      setCargando(false)
    }
  }, [filtros, toast])

  useEffect(() => { cargar() }, [cargar])

  const enviarAviso = async (e) => {
    e.preventDefault()
    if (!aviso.titulo.trim() || !aviso.mensaje.trim()) {
      return toast('Completa el asunto y el mensaje del aviso.', 'error')
    }
    setEnviando(true)
    try {
      const res = await notificacionesService.enviar({
        tipo: 'AVISO_MANUAL',
        nivel: aviso.nivel,
        canal: 'EMAIL',
        origen: 'PANEL_WEB',
        modulo: 'notificaciones',
        destinatario: aviso.destinatario.trim() || undefined,
        titulo: aviso.titulo.trim(),
        mensaje: aviso.mensaje.trim(),
      })
      toast(
        res.estado === 'ENVIADO'
          ? `Aviso enviado por correo a ${res.destinatario || 'gerencia'}.`
          : res.estado === 'ERROR'
            ? `No se pudo enviar por correo: ${res.error_detalle || 'revisa SMTP'}`
            : 'Aviso registrado en el centro de notificaciones.',
        res.estado === 'ERROR' ? 'error' : 'success',
      )
      setAviso({ titulo: '', destinatario: '', mensaje: '', nivel: 'INFO' })
      cargar()
    } catch (err) {
      toast(errorMessage(err), 'error')
    } finally {
      setEnviando(false)
    }
  }

  return (
    <>
      <PageHeader
        title="Notificaciones"
        subtitle="Centro de alertas en tiempo real: ventas, pedidos, stock crítico, caja, WhatsApp y cierre diario."
      >
        <button className="btn-secondary" onClick={cargar} disabled={cargando}>
          <RefreshCw className={`h-4 w-4 ${cargando ? 'animate-spin' : ''}`} /> Actualizar
        </button>
      </PageHeader>

      {offline ? (
        <div className="panel p-6">
          <Aviso tono="aviso">
            El servicio de notificaciones (<b>puerto 8082</b>) no responde en este momento.
            El resto del sistema sigue operando con normalidad; inícialo y pulsa <b>Actualizar</b>.
          </Aviso>
        </div>
      ) : (
        <div className="space-y-5">
          {salud && (
            <div className="flex flex-wrap items-center gap-2 text-sm">
              <Badge tone={salud.modo_correo === 'SMTP' ? 'exito' : 'acento'} punto>
                {salud.modo_correo === 'SMTP' ? 'Despacho SMTP activo' : 'Canal interno activo (SMTP opcional)'}
              </Badge>
              <Badge tone={salud.base_datos === 'OK' ? 'exito' : 'peligro'} punto>
                Base de datos: {salud.base_datos}
              </Badge>
              {resumen?.destinatario_defecto && (
                <span className="text-gris-600">Correo destino: <b>{resumen.destinatario_defecto}</b></span>
              )}
            </div>
          )}

          {resumen && (
            <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
              {[
                ['Alertas (7 días)', resumen.total, 'text-gris-900'],
                ['Enviadas por correo', resumen.enviadas, 'text-exito-600'],
                ['Registradas en panel', resumen.simuladas, 'text-acento-600'],
                ['Con error de envío', resumen.errores, 'text-peligro-600'],
              ].map(([label, val, cls]) => (
                <div key={label} className="panel p-4">
                  <p className="text-xs font-medium uppercase tracking-wide text-gris-500">{label}</p>
                  <p className={`cifra mt-1 text-2xl font-semibold ${cls}`}>{val}</p>
                </div>
              ))}
            </div>
          )}

          <form onSubmit={enviarAviso} className="panel p-4">
            <div className="flex items-center gap-2 text-sm font-semibold text-gris-900">
              <Mail className="h-4 w-4 text-acento-600" /> Enviar aviso manual
            </div>
            <div className="mt-3 grid gap-2.5 sm:grid-cols-[1.4fr_1.2fr_140px]">
              <input
                className="input"
                placeholder="Asunto (ej. Reposición urgente de cemento)"
                value={aviso.titulo}
                onChange={(e) => setAviso({ ...aviso, titulo: e.target.value })}
              />
              <input
                type="email"
                className="input"
                placeholder="Correo destinatario (opcional)"
                value={aviso.destinatario}
                onChange={(e) => setAviso({ ...aviso, destinatario: e.target.value })}
              />
              <select
                className="input"
                aria-label="Nivel del aviso"
                value={aviso.nivel}
                onChange={(e) => setAviso({ ...aviso, nivel: e.target.value })}
              >
                <option value="INFO">Info</option>
                <option value="ADVERTENCIA">Advertencia</option>
                <option value="CRITICO">Crítico</option>
              </select>
            </div>
            <div className="mt-2.5 flex flex-col gap-2.5 sm:flex-row">
              <input
                className="input flex-1"
                placeholder="Detalle del aviso para el equipo o gerencia"
                value={aviso.mensaje}
                onChange={(e) => setAviso({ ...aviso, mensaje: e.target.value })}
              />
              <button className="btn-primary shrink-0" type="submit" disabled={enviando}>
                <Send className="h-4 w-4" /> {enviando ? 'Enviando...' : 'Enviar aviso'}
              </button>
            </div>
          </form>

          <div className="flex flex-wrap gap-2.5">
            <select
              className="input w-52"
              aria-label="Filtrar por estado"
              value={filtros.estado}
              onChange={(e) => setFiltros({ ...filtros, estado: e.target.value, page: 0 })}
            >
              <option value="">Todos los estados</option>
              <option value="ENVIADO">Enviada por correo</option>
              <option value="SIMULADO">Registrada en panel</option>
              <option value="ERROR">Con error</option>
            </select>
            <select
              className="input w-48"
              aria-label="Filtrar por nivel"
              value={filtros.nivel}
              onChange={(e) => setFiltros({ ...filtros, nivel: e.target.value, page: 0 })}
            >
              <option value="">Todos los niveles</option>
              <option value="INFO">Info</option>
              <option value="ADVERTENCIA">Advertencia</option>
              <option value="CRITICO">Crítico</option>
            </select>
          </div>

          <div className="panel overflow-hidden">
            {cargando && !lista ? (
              <Spinner />
            ) : !lista?.items?.length ? (
              <Vacio
                icon={Bell}
                titulo="Sin notificaciones aún"
                texto="Al registrar una venta, pedido, alerta de stock, cierre de caja o solicitud de asesor, aparecerá aquí automáticamente."
              />
            ) : (
              <>
                <ul className="divide-y divide-gris-100">
                  {lista.items.map((n) => {
                    const [tEstado, lEstado] = ESTADOS[n.estado] || ['gris', n.estado]
                    const [tNivel, lNivel] = NIVELES[n.nivel] || ['gris', n.nivel]
                    return (
                      <li key={n.id} className="space-y-1 px-5 py-3.5 text-sm">
                        <div className="flex flex-wrap items-center justify-between gap-2">
                          <div className="flex flex-wrap items-center gap-2">
                            <Badge tone={tEstado} punto>{lEstado}</Badge>
                            <Badge tone={tNivel}>{lNivel}</Badge>
                            <span className="font-semibold text-gris-900">{n.titulo}</span>
                          </div>
                          <span className="text-xs text-gris-500">{fechaHora(n.fecha)}</span>
                        </div>
                        <p className="whitespace-pre-line text-gris-600">{n.mensaje}</p>
                        <div className="flex flex-wrap gap-x-4 gap-y-1 text-xs text-gris-500">
                          <span>Evento: <b>{n.tipo}</b></span>
                          <span>Origen: <b>{n.origen}</b></span>
                          {n.destinatario && <span>Para: <b>{n.destinatario}</b></span>}
                          {n.estado === 'ERROR' && n.error_detalle && (
                            <span className="text-peligro-600">{n.error_detalle}</span>
                          )}
                        </div>
                      </li>
                    )
                  })}
                </ul>
                <div className="flex items-center justify-between border-t border-gris-100 px-5 py-3 text-sm">
                  <span className="text-gris-600">{lista.total_elementos} notificaciones</span>
                  <div className="flex gap-2">
                    <button
                      className="btn-secondary py-1.5"
                      disabled={lista.pagina <= 0}
                      onClick={() => setFiltros({ ...filtros, page: filtros.page - 1 })}
                    >
                      Anteriores
                    </button>
                    <button
                      className="btn-secondary py-1.5"
                      disabled={lista.pagina + 1 >= lista.total_paginas}
                      onClick={() => setFiltros({ ...filtros, page: filtros.page + 1 })}
                    >
                      Siguientes
                    </button>
                  </div>
                </div>
              </>
            )}
          </div>
        </div>
      )}
    </>
  )
}
