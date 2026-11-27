-- =====================================================================================
-- Ahorra+ · V12 · M3 · Cuarentena del archivo de liquidación con hash inválido (decisión U-14, ciclo 2026-11-26-s3)
--
-- R-19: si el SHA-256 del archivo de liquidación del suiche no coincide con su contenido, el archivo NO se concilia:
-- queda registrado con estatus 'hash_invalido' (cuarentena), sin resultados, sin transiciones de pago y sin reversos.
-- Como la fila es única por fecha (fecha_liquidacion UNIQUE, V4), un reintento del mismo día encuentra la cuarentena y
-- no vuelve a descargar ni a conciliar: la invalidez no se "lava".
--
-- Solo se amplía el CHECK de estatus (V4 queda intacta; las filas existentes siguen siendo válidas).
-- =====================================================================================

ALTER TABLE pagos.archivo_liquidacion DROP CONSTRAINT archivo_liquidacion_estatus_check;

ALTER TABLE pagos.archivo_liquidacion ADD CONSTRAINT archivo_liquidacion_estatus_check
    CHECK (estatus IN ('recibido', 'procesado', 'con_diferencias', 'hash_invalido'));
