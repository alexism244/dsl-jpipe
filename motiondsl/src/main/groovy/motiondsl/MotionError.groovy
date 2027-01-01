package motiondsl

/** Erreur levée pendant l'exécution du script (phase 2) ; arrête la compilation. */
class MotionError extends RuntimeException {
    final Diagnostic diagnostic

    MotionError(Diagnostic diagnostic) {
        super(diagnostic.message)
        this.diagnostic = diagnostic
    }
}
