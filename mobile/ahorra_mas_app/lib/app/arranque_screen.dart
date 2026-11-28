import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:go_router/go_router.dart';

import '../core/widgets/libreta.dart';
import '../core/widgets/marca_ahorra.dart';

class ArranqueScreen extends StatelessWidget {
  const ArranqueScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final reducirMovimiento = MediaQuery.disableAnimationsOf(context);
    return Scaffold(
      body: AnnotatedRegion<SystemUiOverlayStyle>(
        value: SystemUiOverlayStyle.light.copyWith(
          statusBarColor: Colors.transparent,
        ),
        child: TapaLibreta(
          child: SafeArea(
            child: Center(
              child: TweenAnimationBuilder<double>(
                tween: Tween(begin: 0, end: 1),
                duration: const Duration(milliseconds: 1800),
                curve: const Interval(0, 0.18, curve: Curves.easeOut),
                onEnd: () => context.go('/login'),
                builder: (_, progreso, logos) => Opacity(
                  opacity: reducirMovimiento ? 1 : progreso,
                  alwaysIncludeSemantics: true,
                  child: logos,
                ),
                child: Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 32),
                  child: Semantics(
                    image: true,
                    label: 'Ahorra+',
                    child: const ExcludeSemantics(
                      child: FittedBox(
                        fit: BoxFit.scaleDown,
                        child: Column(
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            Image(
                              image: MarcaAhorra.iconoApp,
                              width: 152,
                              height: 152,
                            ),
                            SizedBox(height: 24),
                            Image(
                              image: MarcaAhorra.logo,
                              width: 216,
                              height: 45,
                            ),
                          ],
                        ),
                      ),
                    ),
                  ),
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}
