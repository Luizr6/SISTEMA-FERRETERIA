"""
Cliente del segundo microservicio Spring Boot: ferreteria-notificaciones-ms (:8082).

- Si MS_NOTIFICACIONES_URL está vacío, no hace nada.
- El envío se realiza en un hilo aparte con timeout corto: si el microservicio está apagado,
  nunca bloquea ni rompe un pedido o mensaje de WhatsApp.
"""
import json
import logging
import threading
import urllib.error
import urllib.request

from django.conf import settings

log = logging.getLogger('ferreteria')


def _config():
    return getattr(settings, 'MS_NOTIFICACIONES', {}) or {}


def _post(url, api_key, payload, timeout):
    datos = json.dumps(payload, default=str).encode('utf-8')
    req = urllib.request.Request(url, data=datos, method='POST', headers={
        'Content-Type': 'application/json',
        'X-API-Key': api_key,
    })
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            return resp.status
    except urllib.error.HTTPError as e:
        log.warning('Microservicio de notificaciones respondió %s: %s', e.code, e.read()[:200])
    except Exception as e:  # noqa: BLE001 - caído, timeout, DNS…
        log.debug('Microservicio de notificaciones no disponible: %s', e)
    return None


def enviar_notificacion(tipo, titulo, mensaje, *, nivel='INFO', modulo=None,
                        referencia_id=None, destinatario=None):
    """Envía una notificación al microservicio (:8082). Nunca lanza excepciones."""
    cfg = _config()
    url = cfg.get('URL')
    if not url:
        return
    try:
        payload = {
            'tipo': tipo,
            'nivel': nivel,
            'canal': 'EMAIL',
            'origen': 'DJANGO',
            'modulo': modulo,
            'destinatario': destinatario,
            'titulo': (titulo or tipo)[:180],
            'mensaje': mensaje or titulo,
            'referencia_id': str(referencia_id) if referencia_id is not None else None,
        }
        payload = {k: v for k, v in payload.items() if v is not None}
        args = (url, cfg.get('API_KEY', ''), payload, cfg.get('TIMEOUT', 3))
        if cfg.get('SINCRONO'):
            _post(*args)
        else:
            threading.Thread(target=_post, args=args, daemon=True).start()
    except Exception as e:  # noqa: BLE001
        log.warning('Error preparando notificación: %s', e)
