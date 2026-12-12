package cl.zaror.finanzas.storage;

import cl.zaror.finanzas.exception.ApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Guarda las fotos y PDF de comprobantes y boletas en una carpeta del servidor (en Docker, un volumen). */
@Slf4j
@Component
public class ComprobanteStorage {

    public static final long MAX_BYTES = 5L * 1024 * 1024;

    private static final Map<String, String> EXTENSIONES = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "application/pdf", "pdf");

    private final Path directorio;

    public ComprobanteStorage(@Value("${app.comprobantes.directorio:./comprobantes}") String directorio) {
        this.directorio = Path.of(directorio).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.directorio);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo crear la carpeta de comprobantes: " + this.directorio, e);
        }
    }

    public Almacenado guardar(MultipartFile archivo, String prefijo) {
        if (archivo == null || archivo.isEmpty()) {
            throw ApiException.solicitudInvalida("Falta el archivo del comprobante");
        }
        if (archivo.getSize() > MAX_BYTES) {
            throw ApiException.solicitudInvalida("El comprobante no puede superar los 5 MB");
        }

        String tipo = archivo.getContentType() == null ? "" : archivo.getContentType().toLowerCase(Locale.ROOT);
        String extension = EXTENSIONES.get(tipo);
        if (extension == null) {
            throw ApiException.solicitudInvalida("Formato no permitido. Usa JPG, PNG, WEBP o PDF");
        }

        byte[] contenido;
        try {
            contenido = archivo.getBytes();
        } catch (IOException e) {
            throw ApiException.servicioNoDisponible("No se pudo leer el archivo. Intenta nuevamente");
        }
        if (!coincideConLaFirma(contenido, tipo)) {
            throw ApiException.solicitudInvalida("El contenido del archivo no corresponde a su formato");
        }

        String nombre = prefijo + "-" + UUID.randomUUID() + "." + extension;
        try {
            Files.write(directorio.resolve(nombre), contenido);
        } catch (IOException e) {
            throw ApiException.servicioNoDisponible("No se pudo guardar el comprobante. Intenta nuevamente");
        }
        return new Almacenado(nombre, tipo);
    }

    public Resource cargar(String nombre) {
        Path ruta = rutaSegura(nombre);
        if (ruta == null || !Files.isRegularFile(ruta) || !Files.isReadable(ruta)) {
            throw ApiException.noEncontrado("No se encontró el archivo del comprobante");
        }
        return new FileSystemResource(ruta);
    }

    public void eliminar(String nombre) {
        Path ruta = rutaSegura(nombre);
        if (ruta == null) {
            return;
        }
        try {
            Files.deleteIfExists(ruta);
        } catch (IOException e) {
            log.warn("No se pudo borrar el comprobante {}: {}", nombre, e.getMessage());
        }
    }

    private Path rutaSegura(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return null;
        }
        try {
            Path ruta = directorio.resolve(nombre).normalize();
            return ruta.startsWith(directorio) ? ruta : null;
        } catch (InvalidPathException e) {
            return null;
        }
    }

    private static boolean coincideConLaFirma(byte[] b, String tipo) {
        return switch (tipo) {
            case "image/jpeg" -> b.length > 3
                    && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
            case "image/png" -> b.length > 8
                    && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G';
            case "image/webp" -> b.length > 12
                    && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                    && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
            case "application/pdf" -> b.length > 4
                    && b[0] == '%' && b[1] == 'P' && b[2] == 'D' && b[3] == 'F';
            default -> false;
        };
    }

    /** Resultado de guardar un archivo. */
    public record Almacenado(String nombreArchivo, String contentType) {
    }

}
