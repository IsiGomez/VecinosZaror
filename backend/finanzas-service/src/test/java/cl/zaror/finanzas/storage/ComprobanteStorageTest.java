package cl.zaror.finanzas.storage;

import cl.zaror.finanzas.exception.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ComprobanteStorageTest {

    /** Cabecera mínima de un PNG: lo único que revisa el servicio es la firma. */
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};

    private static final byte[] PDF = "%PDF-1.4 contenido".getBytes();

    @TempDir
    Path carpeta;

    private ComprobanteStorage storage;

    @BeforeEach
    void setUp() {
        storage = new ComprobanteStorage(carpeta.toString());
    }

    private static void assertEstado(Throwable error, HttpStatus esperado) {
        assertThat(error).isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(esperado));
    }

    @Test
    void guardar_unPngValido_loDejaConNombreGeneradoPorElServidor() throws Exception {
        MockMultipartFile archivo = new MockMultipartFile("archivo", "../../mi foto.png", "image/png", PNG);

        ComprobanteStorage.Almacenado guardado = storage.guardar(archivo, "pago-12");

        assertThat(guardado.nombreArchivo()).startsWith("pago-12-").endsWith(".png");
        assertThat(guardado.nombreArchivo()).doesNotContain("..").doesNotContain("foto");
        assertThat(guardado.contentType()).isEqualTo("image/png");
        assertThat(Files.readAllBytes(carpeta.resolve(guardado.nombreArchivo()))).isEqualTo(PNG);
    }

    @Test
    void guardar_unPdfValido_funciona() {
        ComprobanteStorage.Almacenado guardado =
                storage.guardar(new MockMultipartFile("archivo", "boleta.pdf", "application/pdf", PDF), "gasto-3");

        assertThat(guardado.nombreArchivo()).startsWith("gasto-3-").endsWith(".pdf");
    }

    @Test
    void guardar_unFormatoNoPermitido_lanza400() {
        MockMultipartFile texto = new MockMultipartFile("archivo", "x.txt", "text/plain", "hola".getBytes());

        assertThatThrownBy(() -> storage.guardar(texto, "pago-1")).satisfies(e -> assertEstado(e, HttpStatus.BAD_REQUEST));
    }

    @Test
    void guardar_unArchivoQueDiceSerPngPeroNoLoEs_lanza400() {
        MockMultipartFile falso = new MockMultipartFile("archivo", "x.png", "image/png", "no soy una imagen".getBytes());

        assertThatThrownBy(() -> storage.guardar(falso, "pago-1")).satisfies(e -> assertEstado(e, HttpStatus.BAD_REQUEST));
    }

    @Test
    void guardar_unArchivoVacioONulo_lanza400() {
        MockMultipartFile vacio = new MockMultipartFile("archivo", "x.png", "image/png", new byte[0]);

        assertThatThrownBy(() -> storage.guardar(vacio, "pago-1")).satisfies(e -> assertEstado(e, HttpStatus.BAD_REQUEST));
        assertThatThrownBy(() -> storage.guardar(null, "pago-1")).satisfies(e -> assertEstado(e, HttpStatus.BAD_REQUEST));
    }

    @Test
    void guardar_unArchivoMasGrandeQueElLimite_lanza400() {
        byte[] grande = new byte[(int) ComprobanteStorage.MAX_BYTES + 1];
        System.arraycopy(PNG, 0, grande, 0, PNG.length);
        MockMultipartFile archivo = new MockMultipartFile("archivo", "x.png", "image/png", grande);

        assertThatThrownBy(() -> storage.guardar(archivo, "pago-1")).satisfies(e -> assertEstado(e, HttpStatus.BAD_REQUEST));
    }

    @Test
    void cargar_devuelveElArchivoGuardado() throws Exception {
        ComprobanteStorage.Almacenado guardado =
                storage.guardar(new MockMultipartFile("archivo", "x.png", "image/png", PNG), "pago-1");

        Resource recurso = storage.cargar(guardado.nombreArchivo());

        assertThat(recurso.exists()).isTrue();
        assertThat(recurso.getContentAsByteArray()).isEqualTo(PNG);
    }

    @Test
    void cargar_unNombreQueIntentaSalirseDeLaCarpeta_lanza404() throws Exception {
        Files.writeString(carpeta.getParent().resolve("secreto.txt"), "no deberías verme");

        assertThatThrownBy(() -> storage.cargar("../secreto.txt")).satisfies(e -> assertEstado(e, HttpStatus.NOT_FOUND));
        assertThatThrownBy(() -> storage.cargar(carpeta.getParent().resolve("secreto.txt").toString()))
                .satisfies(e -> assertEstado(e, HttpStatus.NOT_FOUND));
    }

    @Test
    void cargar_unArchivoQueNoExiste_lanza404() {
        assertThatThrownBy(() -> storage.cargar("no-existe.png")).satisfies(e -> assertEstado(e, HttpStatus.NOT_FOUND));
    }

    @Test
    void eliminar_borraElArchivoYNoFallaSiYaNoEsta() {
        ComprobanteStorage.Almacenado guardado =
                storage.guardar(new MockMultipartFile("archivo", "x.png", "image/png", PNG), "pago-1");

        storage.eliminar(guardado.nombreArchivo());
        storage.eliminar(guardado.nombreArchivo());
        storage.eliminar("../fuera.txt");

        assertThat(Files.exists(carpeta.resolve(guardado.nombreArchivo()))).isFalse();
    }

}
