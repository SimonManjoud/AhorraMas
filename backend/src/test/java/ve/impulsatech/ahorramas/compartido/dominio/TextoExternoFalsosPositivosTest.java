package ve.impulsatech.ahorramas.compartido.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * 2026-11-27-r02 · U-5 (CA-06): MEDICIÓN de falsos positivos de la depuración de texto externo ({@link TextoNoConfiable#paraEvidencia},
 * mismo {@link DetectorPan}, sin cambiar la heurística) sobre los formatos REALES que emiten los simuladores y la app. Semilla fija:
 * determinista. Las tasas se imprimen (línea {@code TASA_FALSOS_POSITIVOS_R02}) para la evidencia y R8.
 *
 * <p>Además fija como RESIDUAL los insumos C-12 y C-13 del cierre de CI (§R2.6): el plan R-02 no cambia el detector (§1, RK-1: el
 * anclaje de R4.8 mantiene en 0 % las referencias {@code S7B-AAAAMMDD-NNNNNN}), así que esas formas se fijan como {@code isFalse()} con
 * su motivo y se mide su alcance; si un cambio futuro del detector las cubre, esta prueba obliga a actualizar el residual.
 */
class TextoExternoFalsosPositivosTest {

    static final int N = 100_000;
    static final String MARCADOR = TextoNoConfiable.MARCADOR_PAN;

    /** Motivos fijos del simulador del suiche ({@code SuicheService.java}) y del KYC ({@code KycService.java}), y los del núcleo. */
    static final List<String> MOTIVOS_FIJOS = List.of("Fondos insuficientes", "Institución no disponible en el suiche",
            "La operación no fue autorizada", "La operación fue reversada", "El código de autorización no corresponde a la operación",
            "Operación no permitida por el emisor", "La tarjeta no existe en el banco emisor indicado", "Operación rechazada por el suiche",
            "Coincidencia en lista de sanciones", "Coincidencia en listas de sanciones", "Prueba de vida no superada",
            "Se requieren referencia, bancoOrigen, refCuentaOrigen, bancoEmisor, refTarjeta y montoCts", "Falta 'referencia'",
            "Código 51", "Código 05", "Código 404", "Código 13", "El suiche no registra la operación", "Rechazado por el suiche",
            "Captura rechazada por el emisor: Operación no permitida por el emisor");

    /** Descripciones del generador del banco simulado ({@code BancoService.java:48-50}, {@code :263-290}) y por omisión ({@code :150-152}). */
    static final List<String> DESCRIPCIONES_FIJAS = List.of("PAGO NOMINA", "PAGO COMERCIO", "PAGO MOVIL SUPERMERCADO",
            "PUNTO DE VENTA FARMACIA", "PUNTO DE VENTA PANADERIA", "PAGO SERVICIO INTERNET", "PAGO MOVIL TRANSPORTE",
            "PUNTO DE VENTA MERCADO", "PAGO SERVICIO ELECTRICIDAD", "COMPRA EN LINEA", "PAGO MOVIL COMIDA", "RECARGA TELEFONIA",
            "TRANSFERENCIA A CUENTA PROPIA", "DEPOSITO EN DIVISAS", "COMPRA CON TARJETA DIVISAS", "COMPRA USDT P2P", "PAGO COMERCIO USDT");

    /** Modelos que manda la app ({@code providers.dart:128}) y los de las pruebas; nombres de meta y alias de la demo y del E2E. */
    static final List<String> TEXTOS_DEL_TITULAR = List.of("Ahorra+ Android", "Ahorra+ iOS", "Pixel 8", "Samsung Galaxy S23",
            "iPhone 15 Pro", "Redmi Note 13 Pro 5G", "Viaje en marzo", "Fondo de emergencia", "Laptop para la universidad",
            "Regalo de diciembre 2026", "Mi cuenta nómina", "Ahorros USD", "general", "pago", "step-up", "revocado_por_usuario",
            // 2026-11-27-r02 ronda 2 (E-4): nombres del titular de la demo (crear_cuenta_demo.ps1), del E2E (prueba_e2e.py), de las pruebas y
            // los de U-7 (acentos, apóstrofo, guion y eñe)
            "María", "Maria", "Gabriela", "Pérez", "Gonzalez", "Rivas", "María José", "D'Angelo", "Pérez-Rojas", "Ñañez");

    @Test
    void ningunFormatoDelSimuladorNiDeLaAppSeMarca() {
        Random azar = new Random(20_261_128L);
        List<String> fijos = new ArrayList<>(MOTIVOS_FIJOS);
        fijos.addAll(DESCRIPCIONES_FIJAS);
        fijos.addAll(TEXTOS_DEL_TITULAR);
        assertThat(fijos).allSatisfy(t -> assertThat(TextoNoConfiable.paraEvidencia(t, TextoNoConfiable.MAX_TEXTO_LIBRE)).as(t).isEqualTo(t));

        int pagoTdc = 0;
        int reverso = 0;
        int kyc = 0;
        int noExiste = 0;
        for (int i = 0; i < N; i++) {
            String referencia = new UUID(azar.nextLong(), azar.nextLong()).toString();   // Idempotency-Key (UUID canónico)
            String ultimos4 = String.format("%04d", azar.nextInt(10_000));
            // BancoService.java:116 y :123: corta(referencia) = 12 primeros caracteres
            pagoTdc += marca("PAGO TDC *" + ultimos4 + " AHORRA+ REF " + referencia.substring(0, 12));
            reverso += marca("REVERSO PAGO TDC AHORRA+ REF " + referencia.substring(0, 12));
            // KycService.java:41: "KYC-" + 8 hex en mayúsculas
            kyc += marca("KYC-" + referencia.substring(0, 8).toUpperCase(Locale.ROOT));
            // SuicheService.java:272 (4xx): el mensaje lleva la referencia completa (UUID)
            noExiste += marca("No existe una operación con la referencia '" + referencia + "'");
        }
        System.out.printf(Locale.ROOT, "TASA_FALSOS_POSITIVOS_R02 semilla=20261128 n=%d fijos=%d/%d pagoTdc=%d reversoTdc=%d kycRef=%d"
                + " suiche4xxNoExiste=%d%n", N, 0, fijos.size(), pagoTdc, reverso, kyc, noExiste);
        assertThat(pagoTdc).as("descripción de pago de TDC del simulador").isZero();
        assertThat(reverso).as("descripción de reverso de TDC del simulador").isZero();
        assertThat(kyc).as("referencia del proveedor KYC del simulador").isZero();
        assertThat(noExiste).as("mensaje 4xx del suiche con el UUID completo (excluido por forma exacta)").isZero();
    }

    private static int marca(String texto) {
        return MARCADOR.equals(TextoNoConfiable.paraEvidencia(texto, TextoNoConfiable.MAX_TEXTO_LIBRE)) ? 1 : 0;
    }

    /**
     * Insumo C-12 (máscaras de hex/UUID): un PAN FUNDIDO en un token hexadecimal de forma exacta (32/40/64 con alguna letra a-f) o en
     * un UUID con alguna letra se enmascara y no se detecta. Residual: la máscara existe para no marcar los UUID y hashes legítimos
     * (0/2 000 en {@code DetectorPanTest}); un PAN separado del identificador por cualquier carácter sí se detecta.
     */
    @Test
    void residualC12UnPanFundidoEnUnHexOUuidDeFormaExactaNoSeDetecta() {
        List<String> fundidos = List.of("4111111111111111abcdef0123456789", "41111111-1111-1111-1111-11111111111a");
        assertThat(fundidos).allSatisfy(x -> assertThat(DetectorPan.contienePan(x)).as("residual C-12: %s", x).isFalse());
        assertThat(TextoNoConfiable.paraEvidencia(fundidos.get(0), 200)).isEqualTo(fundidos.get(0));
        // el mismo PAN separado del identificador sí se detecta (la máscara exige la forma EXACTA y un borde no alfanumérico)
        assertThat(DetectorPan.contienePan("4111111111111111 abcdef0123456789")).isTrue();
        assertThat(DetectorPan.contienePan("41111111-1111-1111-1234-567890123456")).as("forma de UUID solo de dígitos: no se excluye")
                .isTrue();   // el mismo caso de DetectorPanTest
    }

    /**
     * Insumo C-13 (anclaje de las ventanas en un grupo de 4): un PAN agrupado 4-4-4-4 cuyo PRIMER grupo queda pegado a otros dígitos
     * no se detecta. Residual aceptado (U-27/R4.8: sin el anclaje, {@code S7B-AAAAMMDD-NNNNNN} daba 28 % de falsos positivos). Se
     * fijan los tres casos del cierre de CI y se MIDE el alcance: PAN de 16 al azar (Luhn válido) con 1 a 3 dígitos pegados al
     * primer grupo. El mismo PAN contiguo o con su primer grupo intacto se detecta siempre.
     */
    @Test
    void residualC13UnPanCuyoPrimerGrupoQuedaPegadoAOtrosDigitosNoSeDetecta() {
        List<String> casosDelCierre = List.of("Ref 0094111 1111 1111 1111", "2026-11-27T20:11:24.1234111 1111 1111 1111",
                "2026-11-27T20:11:24-04:41 11 1111 1111 1111");
        assertThat(casosDelCierre).allSatisfy(x -> assertThat(DetectorPan.contienePan(x)).as("residual C-13: %s", x).isFalse());
        assertThat(DetectorPan.contienePan("Ref 009 4111 1111 1111 1111")).as("con su primer grupo intacto").isTrue();
        assertThat(DetectorPan.contienePan("Ref 0094111111111111111")).as("contiguo").isTrue();

        Random azar = new Random(20_261_129L);
        int pegadoOculto = 0;
        int intactoDetectado = 0;
        int n = 20_000;
        for (int i = 0; i < n; i++) {
            String p = panAlAzar(azar);
            String agrupado = p.substring(0, 4) + " " + p.substring(4, 8) + " " + p.substring(8, 12) + " " + p.substring(12);
            String prefijo = String.valueOf(1 + azar.nextInt(999));
            pegadoOculto += DetectorPan.contienePan("PAGO TDC " + prefijo + agrupado) ? 0 : 1;
            intactoDetectado += DetectorPan.contienePan("PAGO TDC " + prefijo + " " + agrupado) ? 1 : 0;
        }
        System.out.printf(Locale.ROOT, "RESIDUAL_C13 semilla=20261129 n=%d pegado_al_primer_grupo_no_detectado=%d (%.2f%%)"
                + " con_primer_grupo_intacto_detectado=%d%n", n, pegadoOculto, pegadoOculto * 100.0 / n, intactoDetectado);
        assertThat(intactoDetectado).as("con el primer grupo intacto, siempre").isEqualTo(n);
        assertThat(pegadoOculto).as("el residual existe (se declara en arquitectura.md y R8)").isPositive();
    }

    /** PAN de 16 dígitos al azar con dígito verificador de Luhn calculado aquí (independiente de producción). */
    static String panAlAzar(Random azar) {
        StringBuilder sb = new StringBuilder("4");
        while (sb.length() < 15) {
            sb.append((char) ('0' + azar.nextInt(10)));
        }
        int suma = 0;
        for (int i = 0; i < 15; i++) {
            int d = sb.charAt(14 - i) - '0';
            if (i % 2 == 0) {
                d = d * 2 > 9 ? d * 2 - 9 : d * 2;
            }
            suma += d;
        }
        return sb.append((char) ('0' + (10 - suma % 10) % 10)).toString();
    }

    /** Códigos de los bancos venezolanos (los 4 primeros dígitos de una cuenta de 20). */
    static final List<String> CODIGOS_BANCO = List.of("0102", "0104", "0105", "0108", "0114", "0115", "0128", "0134", "0137", "0138",
            "0146", "0151", "0156", "0157", "0163", "0166", "0168", "0169", "0171", "0172", "0173", "0174", "0175", "0177", "0191");

    /**
     * 2026-11-27-r02 ronda 2 (E-6, X-07; R-M): una descripción o un alias que trae una cuenta bancaria de 20 dígitos queda reemplazado
     * ENTERO por el marcador cuando alguna ventana de 13-19 dígitos de la cuenta pasa Luhn. Es un falso positivo del lado seguro y
     * cosmético (el movimiento se registra; las reglas del Cofre no leen la descripción). NO se exime la forma: un PAN de 16 con 4
     * dígitos delante forma justo una "cuenta de 20" y pasaría entero (cierre §3.6). Se MIDE con semilla fija y se exige que el residual
     * EXISTA: si algún día cae a 0, alguien cambió el detector y tiene que decidirlo (como C-13).
     */
    @Test
    void residualRmUnaDescripcionOAliasConCuentaDe20DigitosQuedaConElMarcador() {
        Random azar = new Random(20_261_130L);
        int contigua = 0;
        int conGuiones = 0;
        int alias = 0;
        for (int i = 0; i < N; i++) {
            String cuenta = CODIGOS_BANCO.get(azar.nextInt(CODIGOS_BANCO.size())) + digitos(azar, 16);
            contigua += marca("TRANSFERENCIA A " + cuenta);
            String otra = CODIGOS_BANCO.get(azar.nextInt(CODIGOS_BANCO.size())) + digitos(azar, 16);
            conGuiones += marca("TRANSF RECIBIDA DE " + otra.substring(0, 4) + "-" + otra.substring(4, 8) + "-" + otra.substring(8, 10) + "-"
                    + otra.substring(10));
            String deAlias = CODIGOS_BANCO.get(azar.nextInt(CODIGOS_BANCO.size())) + digitos(azar, 16);
            // alias: ServicioConsolidado acota a 40 (consolidacion.cuenta_vinculada.alias_usuario)
            alias += MARCADOR.equals(TextoNoConfiable.paraEvidencia("Cuenta " + deAlias, 40)) ? 1 : 0;
        }
        System.out.printf(Locale.ROOT, "RESIDUAL_RM_20 semilla=20261130 n=%d contigua=%d (%.2f%%) guiones_4-4-2-10=%d (%.2f%%) alias=%d (%.2f%%)%n",
                N, contigua, contigua * 100.0 / N, conGuiones, conGuiones * 100.0 / N, alias, alias * 100.0 / N);
        assertThat(contigua).as("cuenta de 20 contigua: el residual existe").isPositive();
        assertThat(conGuiones).as("cuenta de 20 con guiones: el residual existe").isPositive();
        assertThat(alias).as("alias con cuenta de 20: el residual existe").isPositive();
        // controles: lo que NO es cuenta de 20 queda intacto (formas del simulador y cuenta enmascarada)
        assertThat(TextoNoConfiable.paraEvidencia("TRANSFERENCIA A ****1234", TextoNoConfiable.MAX_TEXTO_LIBRE)).isEqualTo("TRANSFERENCIA A ****1234");
        assertThat(TextoNoConfiable.paraEvidencia("TRANSFERENCIA A CUENTA PROPIA", TextoNoConfiable.MAX_TEXTO_LIBRE))
                .isEqualTo("TRANSFERENCIA A CUENTA PROPIA");
    }

    private static String digitos(Random azar, int n) {
        StringBuilder sb = new StringBuilder(n);
        for (int i = 0; i < n; i++) {
            sb.append((char) ('0' + azar.nextInt(10)));
        }
        return sb.toString();
    }
}
