[English](TROUBLESHOOTING.md) | [Español](TROUBLESHOOTING.es.md)

<a id="troubleshooting"></a>

# Solución de problemas

| Síntoma | Comprobar |
| --- | --- |
| Conexión rechazada | Servicio activo, host/puerto, dirección de escucha y firewall correctos; usa HTTPS en versiones con TLS. |
| Error de confianza / PKIX | Importa el certificado público correcto mediante la configuración TLS y confirma su huella. Reinicia después de cambiar la confianza. |
| Nombre de host o SAN incorrecto | La URL debe coincidir con un DNS o IP del certificado. No desactives la verificación. |
| Worker no disponible | ID registrado coincidente, dos tokens correctos, HTTPS en ambos sentidos, confianza y URL del worker accesible. Las notificaciones por sí solas no indican que esté listo. |
| Autenticación rechazada | Los tokens de worker no son contraseñas de usuario. Los tokens central→worker y worker→central deben ser distintos y estar en sus campos correctos. |
| Chat Client no muestra modelos | Descarga y carga un modelo en un worker disponible desde Server Manager. |
| Hugging Face deniega descarga | Revisa permisos del token y acepta las condiciones de licencia/acceso del modelo en Hugging Face. |
| Memoria GPU agotada | Descarga otros modelos de memoria, reduce capas GPU/contexto, elige un modelo menor o ejecuta en CPU. |
| SIGILL en CPU Linux antigua | Usa el paquete CPU legacy si está disponible en la versión. |
| La configuración TLS requiere terminal | Ejecuta primero la configuración interactiva o usa las opciones explícitas de host y huella sin interacción de la guía TLS. |
| Almacén/certificado caducado | Sigue el procedimiento de sustitución; las identidades generadas no se renuevan automáticamente. |

Los registros están en `logs/` bajo el directorio de datos de cada aplicación. La pestaña Logs de Server Manager permite consultar los registros compatibles del central/worker. Consulta [Registros](server/LOGGING.es.md). Al reportar un problema, incluye versión, plataforma/backend y errores relevantes. No publiques tokens, contraseñas, claves privadas ni contenido sensible de las peticiones.
