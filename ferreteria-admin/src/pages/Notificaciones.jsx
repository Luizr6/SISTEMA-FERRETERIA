import { useCallback, useEffect, useState } from 'react'
import { Bell, Mail, RefreshCw, Send } from 'lucide-react'
import { notificacionesService } from '../services/comercial'
import { errorMessage, fechaHora, limpiar } from '../utils/format'
import { useToast } from '../components/ui/Toast'
import PageHeader from '../components/ui/PageHeader'
import Spinner, { Aviso, Vacio } from '../components/ui/Spinner'
import Badge from '../components/ui/Badge'

const ESTADOS = {
  ENVIADO: ['exito', 'Enviado'],
  SIMULADO: ['acento', 'Simulado'],
  ERROR: ['peligro', 'Error'],
  PENDIENTE: ['aviso', 'Pendiente'],
}

const NIVELES = {
  INFO: ['gris', 'Info'],
  ADVERTENCIA: ['aviso', 'Advertencia'],
  ALERTA: ['aviso', 'Alerta'],
  CRITICO: ['peligro', 'Crítico'],
}

/** Historial y pruebas del microservicio de notificaciones (Spring Boot :8082). */
export default function Notificaciones() {
  const toast = useToast()
  const [salud, setSalud] = useState(null)
  const [resumen, setResumen] = useState(null)
  const [lista, setLista] = useState(null)
  const [cargando, setCargando] = useState(true)
  const [offline, setOffline] = useState(false)
  const [filtros, setFiltros] = useState({ estado: '', nivel: '', page: 0 })
  const [prueba, setPrueba] = useState({ destinatario: '', mensaje: '' })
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

  const enviarPrueba = async (e) => {
    e.preventDefault()
    setEnviando(true)
    try {
      const res = await notificacionesService.probar({
        destinatario: prueba.destinatario.trim() || undefined,
        mensaje: prueba.mensaje.trim() || undefined,
      })
      toast(
        res.estado === 'ENVIADO'
          ? `Correo enviado a ${res.destinatario || 'destinatario configurado'}.`
          : res.estado === 'SIMULADO'
            ? 'Notificación registrada en modo SIMULADO (sin credenciales SMTP).'
            : `No se pudo enviar: ${res.error_detalle || 'revisa SMTP'}`,
        res.estado === 'ERROR' ? 'error' : 'success',
      )
      setPrueba({ destinatario: '', mensaje: '' })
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
        subtitle="Despacho centralizado de alertas por correo desde el microservicio Spring Boot (:8082)."
      >
        <button className="btn-secondary" onClick={cargar} disabled={cargando}>
          <RefreshCw className={`h-4 w-4 ${cargando ? 'animate-spin' : ''}`} /> Actualizar
        </button>
      </PageHeader>

      {offline ? (
        <div className="panel p-6">
          <Aviso tono="aviso">
            El microservicio de notificaciones (<b>Spring Boot :8082</b>) no responde en este momento.
            El resto del sistema sigue funcionando con normalidad; levántalo con <code>mvn spring-boot:run</code> en{' '}
            <code>Spring/ferreteria-notificaciones-ms</code> y pulsa <b>Actualizar</b>.
          </Aviso>
        </div>
      ) : (
        <div className="space-y-5">
          {salud && (
            <div className="flex flex-wrap items-center gap-2 text-sm">
              <Badge tone={salud.modo_correo === 'SMTP' ? 'exito' : 'acento'} punto>
                Correo: {salud.modo_correo === 'SMTP' ? 'SMTP real activo' : 'Modo simulado'}
              </Badge>
              <Badge tone={salud.base_datos === 'OK' ? 'exito' : 'peligro'} punto>
                Base de datos: {salud.base_datos}
              </Badge>
              {resumen?.destinatario_defecto && (
                <span className="text-gris-600">Destino por defecto: <b>{resumen.destinatario_defecto}</b></span>
              )}
            </div>
          )}

          {resumen && (
            <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
              {[
                ['Últimos 7 días', resumen.total, 'text-gris-900'],
                ['Enviadas (SMTP)', resumen.enviadas, 'text-exito-600'],
                ['Simuladas', resumen.simuladas, 'text-acento-600'],
                ['Con error', resumen.errores, 'text-peligro-600'],
              ].map(([label, val, cls]) => (
                <div key={label} className="panel p-4">
                  <p className="text-xs font-medium uppercase tracking-wide text-gris-500">{label}</p>
                  <p className={`cifra mt-1 text-2xl font-semibold ${cls}`}>{val}</p>
                </div>
              ))}
            </div>
          )}

          <form onSubmit={enviarPrueba} className="panel p-4">
            <div className="flex items-center gap-2 text-sm font-semibold text-gris-900">
              <Mail className="h-4 w-4 text-acento-600" /> Enviar notificación de prueba
            </div>
            <div className="mt-3 grid gap-2.5 sm:grid-cols-[1fr_2fr_auto]">
              <input
                type="email"
                className="input"
                placeholder="Destinatario (opcional: usa el por defecto)"
                value={prueba.destinatario}
                onChange={(e) => setPrueba({ ...prueba, destinatario: e.target.value })}
              />
              <input
                className="input"
                placeholder="Mensaje de prueba (opcional)"
                value={prueba.mensaje}
                onChange={(e) => setPrueba({ ...prueba, mensaje: e.target.value })}
              />
              <button className="btn-primary" type="submit" disabled={enviando}>
                <Send className="h-4 w-4" /> {enviando ? 'Enviando...' : 'Probar envío'}
              </button>
            </div>
          </form>

          <div className="flex flex-wrap gap-2.5">
            <select
              className="input w-48"
              aria-label="Filtrar por estado"
              value={filtros.estado}
              onChange={(e) => setFiltros({ ...filtros, estado: e.target.value, page: 0 })}
            >
              <option value="">Todos los estados</option>
              <option value="ENVIADO">Enviado</option>
              <option value="SIMULADO">Simulado</option>
              <option value="ERROR">Error</option>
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
              <Vacio icon={Bell} titulo="Sin notificaciones" texto="Aún no hay notificaciones registradas con estos filtros." />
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
                          <span>Tipo: <b>{n.tipo}</b></span>
                          <span>Origen: <b>{n.origen}</b></span>
                          {n.destinatario && <span>Para: <b>{n.destinatario}</b></span>}
                          {n.error_detalle && <span className="text-peligro-600">{n.error_detalle}</span>}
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
