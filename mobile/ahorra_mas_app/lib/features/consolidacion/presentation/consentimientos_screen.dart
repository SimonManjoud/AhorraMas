import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../../core/di/providers.dart';
import '../../../core/theme/app_theme.dart';
import '../../../core/util/fechas.dart';
import '../../../core/widgets/comunes.dart';
import '../domain/consolidacion_models.dart';
import 'consolidacion_providers.dart';
import 'vincular_bancos.dart';

/// Estado del consentimiento en palabras ("activo" → "Activo").
String _estadoLegible(String estatus) => switch (estatus) {
      'activo' => 'Activo',
      'pendiente' => 'Pendiente',
      'revocado' => 'Revocado',
      'vencido' => 'Vencido',
      'rechazado' => 'Rechazado',
      '' => '—',
      _ => '${estatus[0].toUpperCase()}${estatus.substring(1)}',
    };

/// Gestión de consentimientos Open Banking: ver estado y revocar.
class ConsentimientosScreen extends ConsumerWidget {
  const ConsentimientosScreen({super.key});

  Future<void> _revocar(BuildContext context, WidgetRef ref, Consentimiento c) async {
    final ok = await confirmar(
      context,
      titulo: 'Revocar ${c.institucion}',
      mensaje: 'Ahorra+ dejará de leer tus cuentas de ${c.institucion} y no podrá debitar para '
          'pagar tus TDC. Puedes volver a vincularla cuando quieras.',
      aceptar: 'Revocar',
      peligroso: true,
    );
    if (!ok) return;
    try {
      await ref.read(consolidacionRepositoryProvider).revocarConsentimiento(c.idConsentimiento);
      ref.invalidate(consentimientosProvider);
      ref.invalidate(consolidadoProvider);
      if (context.mounted) mostrarMensaje(context, 'Vínculo con ${c.institucion} revocado.');
    } catch (e) {
      if (context.mounted) mostrarError(context, e);
    }
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final colores = AhorraColores.of(context);
    final cs = Theme.of(context).colorScheme;
    final lista = ref.watch(consentimientosProvider);
    return Scaffold(
      appBar: AppBar(title: const Text('Vínculos con bancos')),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: () => iniciarVinculacion(context, ref),
        icon: const Icon(Icons.add_link),
        label: const Text('Vincular'),
      ),
      body: RefreshIndicator(
        onRefresh: () async => ref.invalidate(consentimientosProvider),
        child: VistaAsync<List<Consentimiento>>(
          valor: lista,
          alReintentar: () => ref.invalidate(consentimientosProvider),
          datos: (items) => ListView(
            padding: const EdgeInsets.fromLTRB(16, 8, 16, 96),
            children: [
              const AvisoSinClaves(),
              const SizedBox(height: 12),
              // Vacío solo con texto e icono, como en la base (UI-14): vincular sigue en el botón
              // flotante «Vincular», el único acceso de la base.
              if (items.isEmpty)
                const EstadoVacio(
                  icono: Icons.link,
                  titulo: 'Aún no vinculas bancos',
                  texto: 'Autoriza a tu banco desde su propia banca en línea: Ahorra+ nunca ve tus claves '
                      'y puedes revocar el permiso cuando quieras.',
                ),
              for (final c in items) ...[
                Card(
                  child: ListTile(
                    title: Text(c.institucion, style: const TextStyle(fontWeight: FontWeight.w600)),
                    subtitle: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        const SizedBox(height: 6),
                        // Estado legible bajo el título (antes iba crudo, "activo", como leading).
                        EtiquetaEstado(
                          texto: _estadoLegible(c.estatus),
                          color: switch (c.estatus) {
                            'activo' => colores.exito,
                            'pendiente' => colores.enProceso,
                            _ => cs.outline,
                          },
                        ),
                        const SizedBox(height: 6),
                        Text([
                          'Lectura de saldos${c.permiteDebitoTdc ? ' - débito para TDC' : ''}',
                          if (c.fechaVencimiento != null) 'Vence ${Fechas.corta(c.fechaVencimiento)}',
                        ].join('\n')),
                      ],
                    ),
                    isThreeLine: true,
                    trailing: c.estatus == 'activo' || c.estatus == 'pendiente'
                        ? IconButton(
                            tooltip: 'Revocar',
                            icon: const Icon(Icons.link_off),
                            onPressed: () => _revocar(context, ref, c),
                          )
                        : null,
                  ),
                ),
                const SizedBox(height: 8),
              ],
            ],
          ),
        ),
      ),
    );
  }
}
