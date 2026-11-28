import 'package:flutter/material.dart';

import '../../../../core/money/dinero.dart';
import '../../../../core/theme/app_theme.dart';
import '../../../../core/util/fechas.dart';
import '../../../../core/widgets/dinero_widgets.dart';
import '../../../../core/widgets/libreta.dart';
import '../../domain/cofre_models.dart';
import '../../../../core/widgets/texto_enfasis.dart';

IconData iconoCategoria(CategoriaMeta c) => switch (c) {
  CategoriaMeta.viaje => Icons.flight_takeoff,
  CategoriaMeta.emergencia => Icons.health_and_safety_outlined,
  CategoriaMeta.estudio => Icons.school_outlined,
  CategoriaMeta.salud => Icons.favorite_outline,
  CategoriaMeta.hogar => Icons.home_outlined,
  CategoriaMeta.otro => Icons.star_outline,
};

/// Etiqueta de estado (4 px, DESIGN.md Shapes). No es un sello: el sello violeta es uno por vista.
class EtiquetaLibro extends StatelessWidget {
  const EtiquetaLibro(this.texto, {super.key, this.color});

  final String texto;
  final Color? color;

  @override
  Widget build(BuildContext context) {
    final col = color ?? AhorraColores.of(context).tinta;
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 3),
      decoration: BoxDecoration(
        color: col.withValues(alpha: 0.08),
        border: Border.all(color: col.withValues(alpha: 0.55)),
        borderRadius: BorderRadius.circular(4),
      ),
      child: Text(
        texto,
        style: AppTheme.rubrica(color: col, tamano: 11).copyWith(fontWeight: FontWeight.w600),
      ),
    );
  }
}

/// "Ruta del día": la meta convertida en la micro-acción de hoy. Va dentro de una lámina
/// (la pone quien la usa); ya no lleva la regla doble de la versión 1.
class RutaDelDiaCard extends StatelessWidget {
  const RutaDelDiaCard({super.key, required this.ruta, this.alApartar, this.ocupado = false});

  final RutaDelDia ruta;

  /// Aporte de un toque con `origen = cuota_del_dia`.
  final VoidCallback? alApartar;
  final bool ocupado;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final t = Theme.of(context).textTheme;
    final cumplida = ruta.cumplida;
    final (etiqueta, color) = switch (ruta.estatus) {
      'cumplida' => ('Cumplida', c.exito),
      'parcial' => ('Parcial', c.tinta),
      'colchon' => ('Día colchón', c.colchon),
      'omitida' => ('Omitida', c.tintaGris),
      _ => ('Pendiente', c.tinta),
    };
    final detalle = t.bodySmall?.copyWith(color: c.tintaGris);
    return Column(
      key: const ValueKey('ruta-del-dia'),
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        Padding(
          padding: const EdgeInsets.symmetric(vertical: 4),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Align(
                alignment: Alignment.centerRight,
                child: EtiquetaLibro(etiqueta, color: color),
              ),
              const SizedBox(height: 10),
              TextoEnfasis(ruta.mensaje, style: t.headlineSmall?.copyWith(color: c.tinta)),
              const SizedBox(height: 8),
              // La fecha es la del periodo de la cuota, no la de la tasa (R-07, E-4): no va entre
              // paréntesis tras la tasa, que es como la app rotula la fecha de una tasa.
              Text(
                '${ruta.fecha == null ? 'Cuota' : 'Cuota del ${Fechas.libreta(ruta.fecha)}'}: '
                '${Dinero.usd(ruta.montoSugeridoUsdCts)} - ${Dinero.bs(ruta.montoSugeridoBsCts)} '
                'a tasa BCV fijada para la cuota (${Dinero.tasa(ruta.tasaValorBsX10000)})',
                style: detalle,
              ),
              Text(
                '${ruta.periodosRestantes} ${ruta.periodosRestantes == 1 ? 'periodo restante' : 'periodos restantes'}'
                '${ruta.aportadoHoyUsdCts > 0 ? ' - hoy llevas ${Dinero.usd(ruta.aportadoHoyUsdCts)}' : ''}',
                style: detalle,
              ),
              if (alApartar != null && !cumplida) ...[
                const SizedBox(height: 14),
                SizedBox(
                  width: double.infinity,
                  child: FilledButton(
                    key: const ValueKey('btn-apartar-cuota'),
                    onPressed: ocupado ? null : alApartar,
                    child: ocupado
                        ? SizedBox(
                            width: 20,
                            height: 20,
                            child: CircularProgressIndicator(strokeWidth: 2, color: c.tintaGris),
                          )
                        : FittedBox(
                            fit: BoxFit.scaleDown,
                            child: Row(
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                Text('Apartar ${Dinero.usd(ruta.faltanteHoyUsdCts)}'),
                                const SizedBox(width: 10),
                                Text(
                                  Dinero.bs(Dinero.usdABs(ruta.faltanteHoyUsdCts, ruta.tasaValorBsX10000)),
                                  style: AppTheme.cifra(tamano: 13, color: c.sobreTapa.withValues(alpha: 0.8)),
                                ),
                              ],
                            ),
                          ),
                  ),
                ),
              ],
            ],
          ),
        ),
      ],
    );
  }
}

/// Meta como bloque de la hoja (no como tarjeta): nombre, sello estampado, tira de progreso,
/// cifras en USD con su par en Bs (Dos Monedas) y la línea de hoy.
///
/// [conSello] estampa el Sello de compromiso violeta; solo una meta por vista debe llevarlo.
/// [tasaBsX10000] y [fechaTasa] son la tasa de la vista (la misma del encabezado «Mis metas»):
/// con tasa, cada cifra en USD lleva su «≈ Bs»; sin tasa no se inventa ningún Bs (R0-2). La meta
/// [destacada] rotula esa tasa junto a cada «≈ Bs» (E-3): en el Cofre va pegada a la Ruta, que
/// muestra otra tasa (la fijada para la cuota), y «Mis metas» queda a más de una pantalla.
class MetaCard extends StatelessWidget {
  const MetaCard({
    super.key,
    required this.meta,
    this.onTap,
    this.conSello = true,
    this.mostrarCuota = true,
    this.tasaBsX10000,
    this.fechaTasa,
    this.destacada = false,
  });

  final Meta meta;
  final VoidCallback? onTap;
  final bool conSello;

  /// Oculta la línea "Hoy toca" cuando la cuota ya se muestra como cifra protagonista.
  final bool mostrarCuota;
  final int? tasaBsX10000;

  /// Fecha de la tasa de la vista. En «Mis metas» el rótulo lo lleva el encabezado; en la meta
  /// [destacada], cada «≈ Bs» (E-3).
  final DateTime? fechaTasa;

  /// La meta del día (nombre a escala de titular).
  final bool destacada;

  String? _bs(int usdCts) {
    final t = tasaBsX10000;
    if (t == null || t <= 0) return null;
    return '≈ ${Dinero.bs(Dinero.usdABs(usdCts, t))}';
  }

  /// Rótulo de la tasa de la vista en la meta destacada (E-3); `null` sin tasa o en «Mis metas».
  String? get _rotuloTasa {
    final t = tasaBsX10000;
    if (!destacada || t == null || t <= 0) return null;
    return Equivalencia.rotulo(fechaTasa);
  }

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final t = Theme.of(context).textTheme;
    final cuota = meta.cuotaHoy;
    final sello = meta.selloActivo;
    final acumuladoBs = _bs(meta.acumuladoUsdCts);
    final objetivoBs = _bs(meta.montoObjetivoUsdCts);
    final rotuloTasa = _rotuloTasa;
    final conRotulo = rotuloTasa == null ? '' : ' $rotuloTasa';
    // Par en Bs del monto sellado (DESIGN.md › Sello estampado: la estampa va solo en USD y el texto
    // de al lado lleva el Bs, E-5). En Tinta Gris, nunca violeta: Un Sello por vista.
    final selladoBs = sello == null ? null : _bs(sello.montoSelladoUsdCts);
    // Estado y sello sin estampa van en un Wrap bajo el nombre: nunca le quitan ancho (R0-5).
    final marcas = <Widget>[
      if (!meta.activa) EtiquetaLibro(meta.estatus, color: c.tintaGris),
      if (sello != null && !conSello)
        Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(Icons.lock_outline, size: 14, color: c.tintaGris),
            const SizedBox(width: 4),
            Flexible(
              child: Text(
                '${Dinero.usd(sello.montoSelladoUsdCts)} sellado'
                '${selladoBs == null ? '' : ' ($selladoBs$conRotulo)'}',
                key: ValueKey('meta-sellado-${meta.idMeta}'),
                style: AppTheme.cifra(tamano: 12, color: c.tintaGris),
              ),
            ),
          ],
        ),
    ];
    // Con estampa, el par en Bs va en su línea a todo el ancho, justo bajo el nombre y la estampa:
    // en la columna del nombre (al lado de la estampa) se partiría en varias líneas.
    final selladoConEstampa = sello != null && conSello && selladoBs != null
        ? Text(
            '$selladoBs sellados$conRotulo',
            key: ValueKey('meta-sellado-${meta.idMeta}'),
            style: AppTheme.cifra(tamano: 12, color: c.tintaGris),
          )
        : null;
    final faltanteBs = cuota == null ? null : _bs(cuota.faltanteHoyUsdCts);
    final estampa = sello != null && conSello
        ? SelloRectangular(
            titulo: 'Sellado',
            detalle: '${Dinero.usd(sello.montoSelladoUsdCts)} - ${Fechas.libreta(sello.fechaLiberacion)}',
          )
        : null;
    return Material(
      type: MaterialType.transparency,
      child: InkWell(
        onTap: onTap,
        child: Padding(
          padding: const EdgeInsets.symmetric(vertical: 14),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              // La estampa va a la derecha del nombre; con texto grande (ancho útil < 300 dp de texto
              // base) baja bajo el nombre y nunca lo parte palabra por palabra (R0-5).
              LayoutBuilder(
                builder: (context, l) {
                  final escala = MediaQuery.textScalerOf(context).scale(100) / 100;
                  final alLado = l.maxWidth / escala >= 300;
                  final nombre = Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        meta.nombre,
                        maxLines: 2,
                        overflow: TextOverflow.ellipsis,
                        style: (destacada ? t.headlineSmall : t.titleMedium)?.copyWith(fontWeight: FontWeight.w800),
                      ),
                      const SizedBox(height: 2),
                      Rubrica('${meta.categoria.etiqueta} - ${meta.frecuenciaCuota.etiqueta}'),
                      if (marcas.isNotEmpty) ...[
                        const SizedBox(height: 6),
                        Wrap(
                          spacing: 10,
                          runSpacing: 6,
                          crossAxisAlignment: WrapCrossAlignment.center,
                          children: marcas,
                        ),
                      ],
                    ],
                  );
                  if (estampa == null) return nombre;
                  if (!alLado) {
                    return Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        nombre,
                        const SizedBox(height: 10),
                        Padding(padding: const EdgeInsets.only(left: 4), child: estampa),
                      ],
                    );
                  }
                  return Row(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Expanded(child: nombre),
                      Padding(padding: const EdgeInsets.only(left: 10, top: 4, right: 4), child: estampa),
                    ],
                  );
                },
              ),
              if (selladoConEstampa != null) ...[const SizedBox(height: 8), selladoConEstampa],
              const SizedBox(height: 14),
              TiraProgreso(fraccion: Dinero.fraccionPb(meta.progresoPb)),
              const SizedBox(height: 8),
              Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Expanded(
                    child: FittedBox(
                      fit: BoxFit.scaleDown,
                      alignment: Alignment.centerLeft,
                      child: Row(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          Text(
                            Dinero.usd(meta.acumuladoUsdCts),
                            style: AppTheme.cifra(tamano: 14, peso: FontWeight.w700, color: c.tinta),
                          ),
                          Text(' de ', style: t.bodySmall?.copyWith(color: c.tintaGris)),
                          Text(
                            Dinero.usd(meta.montoObjetivoUsdCts),
                            style: AppTheme.cifra(tamano: 14, color: c.tinta),
                          ),
                        ],
                      ),
                    ),
                  ),
                  const SizedBox(width: 8),
                  Text(Fechas.libretaAnio(meta.fechaObjetivo), style: AppTheme.cifra(tamano: 12, color: c.tintaGris)),
                ],
              ),
              if (acumuladoBs != null && objetivoBs != null)
                Row(
                  // Centrada: con texto grande el FittedBox achica las cifras y el rótulo no.
                  crossAxisAlignment: CrossAxisAlignment.center,
                  children: [
                    Expanded(
                      child: FittedBox(
                        fit: BoxFit.scaleDown,
                        alignment: Alignment.centerLeft,
                        child: Text(
                          '$acumuladoBs de $objetivoBs',
                          key: ValueKey('meta-bs-${meta.idMeta}'),
                          maxLines: 1,
                          style: AppTheme.cifra(tamano: 12, peso: FontWeight.w500, color: c.tintaGris),
                        ),
                      ),
                    ),
                    // Meta destacada: la tasa de la vista cierra la misma línea del «≈ Bs» (E-3).
                    if (rotuloTasa != null) ...[
                      const SizedBox(width: 8),
                      Text(
                        rotuloTasa,
                        key: ValueKey('meta-bs-tasa-${meta.idMeta}'),
                        style: AppTheme.cifra(tamano: 12, peso: FontWeight.w500, color: c.tintaGris),
                      ),
                    ],
                  ],
                ),
              if (cuota != null && meta.activa && mostrarCuota) ...[
                const SizedBox(height: 10),
                if (cuota.cumplida)
                  Row(
                    children: [
                      Icon(Icons.check, size: 16, color: c.exito),
                      const SizedBox(width: 6),
                      Expanded(child: Text('Cuota de hoy cumplida', style: t.bodySmall)),
                    ],
                  )
                else
                  Row(
                    crossAxisAlignment: CrossAxisAlignment.end,
                    children: [
                      Text(cuota.estatus == 'colchon' ? 'Hoy (día colchón)' : 'Hoy toca', style: t.bodySmall),
                      const SizedBox(width: 8),
                      const Expanded(
                        child: Padding(padding: EdgeInsets.only(bottom: 5), child: GuiaPunteada()),
                      ),
                      const SizedBox(width: 8),
                      // Cifras en una sola línea que se encoge antes de desbordar (texto grande).
                      ConstrainedBox(
                        constraints: const BoxConstraints(maxWidth: 150),
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.end,
                          children: [
                            FittedBox(
                              fit: BoxFit.scaleDown,
                              child: Text(
                                Dinero.usd(cuota.faltanteHoyUsdCts),
                                maxLines: 1,
                                style: AppTheme.cifra(tamano: 14, peso: FontWeight.w700, color: c.tinta),
                              ),
                            ),
                            if (faltanteBs != null)
                              FittedBox(
                                fit: BoxFit.scaleDown,
                                child: Text(
                                  faltanteBs,
                                  maxLines: 1,
                                  style: AppTheme.cifra(tamano: 12, peso: FontWeight.w500, color: c.tintaGris),
                                ),
                              ),
                            if (faltanteBs != null && rotuloTasa != null)
                              Text(
                                rotuloTasa,
                                textAlign: TextAlign.end,
                                style: AppTheme.cifra(tamano: 12, peso: FontWeight.w500, color: c.tintaGris),
                              ),
                          ],
                        ),
                      ),
                    ],
                  ),
              ],
            ],
          ),
        ),
      ),
    );
  }
}

/// Racha como encabezado de folio: días, multiplicador y colchones. Si [onTap], **todo** el
/// resumen (encabezado y línea de colchones) es un solo gesto que abre la Racha, como en
/// `b36bd99:262-292` (E-13). El encabezado solo pinta el chevron: no crea un segundo gesto (E-15).
class RachaResumen extends StatelessWidget {
  const RachaResumen({super.key, required this.racha, this.onTap});

  final Racha racha;
  final VoidCallback? onTap;

  @override
  Widget build(BuildContext context) {
    final c = AhorraColores.of(context);
    final activa = racha.diasConsecutivos > 0;
    final resumen = Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        EncabezadoFolio(
          activa ? '${racha.diasConsecutivos} días de racha' : 'Empieza tu racha hoy',
          detalle: Dinero.multiplicador(racha.multiplicadorX100),
          chevron: onTap != null,
        ),
        const SizedBox(height: 8),
        Text(
          '${racha.colchonesDisponibles} '
          '${racha.colchonesDisponibles == 1 ? 'colchón libre' : 'colchones libres'}'
          '${racha.aporteHoy ? ' - ya aportaste hoy' : ''}',
          style: AppTheme.cifra(tamano: 12.5, peso: FontWeight.w500, color: c.tintaGris),
        ),
      ],
    );
    if (onTap == null) return resumen;
    return Material(type: MaterialType.transparency, child: InkWell(onTap: onTap, child: resumen));
  }
}

/// Marcas de los últimos días de racha: aporte lleno, día colchón punteado, sin aporte vacío.
class FranjaDias extends StatelessWidget {
  const FranjaDias({super.key, required this.dias, this.columnas = 8});

  final List<DiaRacha> dias;
  final int columnas;

  @override
  Widget build(BuildContext context) {
    final ordenados = [...dias]..sort((a, b) => a.fecha.compareTo(b.fecha));
    return LayoutBuilder(
      builder: (context, restricciones) {
        const hueco = 6.0;
        final ancho = (restricciones.maxWidth - hueco * (columnas - 1)) / columnas;
        return Wrap(
          spacing: hueco,
          runSpacing: hueco,
          children: [
            for (final d in ordenados)
              SizedBox(
                width: ancho,
                child: MarcaDia(
                  etiqueta: d.fecha.day.toString().padLeft(2, '0'),
                  tipo: switch (d.tipo) {
                    TipoDiaRacha.aporte => TipoMarca.aporte,
                    TipoDiaRacha.colchon => TipoMarca.colchon,
                    TipoDiaRacha.sinAporte => TipoMarca.sinAporte,
                  },
                  descripcion:
                      '${Fechas.media(d.fecha)} - ${switch (d.tipo) {
                        TipoDiaRacha.aporte => 'aporte',
                        TipoDiaRacha.colchon => 'día colchón',
                        TipoDiaRacha.sinAporte => 'sin aporte',
                      }}',
                ),
              ),
          ],
        );
      },
    );
  }
}
