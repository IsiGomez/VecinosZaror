package cl.zaror.finanzas.storage;

import org.springframework.core.io.Resource;

/** Archivo de un comprobante listo para entregar, con su tipo. */
public record ComprobanteDescarga(Resource recurso, String contentType) {
}
