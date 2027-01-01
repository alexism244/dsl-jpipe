package motiondsl.model

/** Couleur opaque, écrite hex('#RRGGBB') dans le DSL. */
class Color {
    final int r, g, b

    Color(int r, int g, int b) {
        this.r = r; this.g = g; this.b = b
    }

    /** Lottie écrit les couleurs en RGBA sur l'échelle 0 à 1. */
    List<Double> toLottie() {
        [r, g, b].collect { (it / 255d).round(3) } + [1d]
    }

    String toHex() {
        String.format('#%02x%02x%02x', r, g, b)
    }
}
