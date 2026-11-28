-- =====================================================================================
-- Ahorra+ · V11 · M4 · Etiqueta honesta de la versión del asistente de IA (decisión U-01, ciclo 2026-11-26-s3)
--
-- La semilla V9 publicó ('reglas-1.2', 'modelo-0.3') como si existiera un modelo entrenado con datos
-- sintéticos. No existe: el perfil lo calculan las reglas versionadas reglas-1.2 (ClasificadorPerfil) y el
-- proveedor LLM simulado sim-llm-1.0 solo redacta la explicación con datos seudonimizados.
--
-- Se retira la versión anterior y se publica la real. Las evaluaciones históricas conservan su versión
-- (FK id_version), así que la auditoría sigue mostrando con qué etiqueta se emitieron. No se edita V9.
-- El índice parcial version_activa_uk (V5) garantiza una sola versión activa.
-- =====================================================================================

UPDATE perfilia.version_modelo_ia
   SET estatus = 'retirada'
 WHERE version_reglas = 'reglas-1.2' AND version_modelo = 'modelo-0.3' AND estatus = 'activa';

INSERT INTO perfilia.version_modelo_ia (version_reglas, version_modelo, fecha_publicacion, estatus)
VALUES ('reglas-1.2', 'sim-llm-1.0', DATE '2026-11-26', 'activa');
