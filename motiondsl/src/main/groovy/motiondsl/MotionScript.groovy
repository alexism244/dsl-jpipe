package motiondsl

import motiondsl.model.Circle
import motiondsl.model.Color
import motiondsl.model.Scene
import motiondsl.model.Visual

/**
 * Classe de base de tout script *.motion.groovy : ses méthodes sont le vocabulaire du DSL.
 * Chaque méthode construit un nœud du modèle et note la ligne du script qui l'a appelée.
 */
abstract class MotionScript extends Script {

    /** La scène déclarée par le script ; null tant que scene n'a pas été appelé. */
    Scene sceneModel

    /** scene width: 300, height: 200 [, fps: 60] [, background: hex('#FFFFFF')] */
    Scene scene(Map args) {
        Integer line = callerLine()
        checkArgs('scene', args, ['width', 'height', 'fps', 'background'], ['width', 'height'], line)
        if (sceneModel) {
            throw fail('E-SCENE-02', "scène déjà déclarée (l. ${sceneModel.line})", line)
        }
        int width = intArg('scene', 'width', args.width, 1, 4096, line)
        int height = intArg('scene', 'height', args.height, 1, 4096, line)
        int fps = args.containsKey('fps') ? intArg('scene', 'fps', args.fps, 1, 120, line) : 60
        Color background = args.containsKey('background') ? colorArg('scene', 'background', args.background, line) : null
        sceneModel = new Scene(width: width, height: height, fps: fps, background: background, line: line)
    }

    /** place circle(...), at: [x, y] — pose un élément dans la scène. */
    Visual place(Map args, Visual element) {
        Integer line = callerLine()
        requireScene('place', line)
        checkArgs('place', args, ['at'], [], line)
        if (args.containsKey('at')) {
            element.at = pointArg('place', 'at', args.at, line)
        }
        sceneModel.elements << element
        element
    }

    /** Variante sans argument nommé : place circle(...) pose l'élément en [0, 0]. */
    Visual place(Visual element) {
        place([:], element)
    }

    /** circle(radius: 40 [, fill: hex('#3B82F6')]) */
    Circle circle(Map args) {
        Integer line = callerLine()
        checkArgs('circle', args, ['radius', 'fill'], ['radius'], line)
        if (!(args.radius instanceof Number) || (args.radius as Number) <= 0) {
            throw fail('E-TYPE-01', "'radius' attend un nombre positif, reçu ${args.radius}", line)
        }
        Color fill = args.containsKey('fill') ? colorArg('circle', 'fill', args.fill, line) : null
        new Circle(radius: args.radius as Number, fill: fill, line: line)
    }

    /** hex('#RRGGBB') */
    Color hex(String code) {
        if (!(code ==~ /#[0-9A-Fa-f]{6}/)) {
            throw fail('E-COLOR-01', "couleur invalide '${code}' : 6 chiffres hexadécimaux attendus (ex. '#1D9E75')", callerLine())
        }
        new Color(Integer.parseInt(code[1..2], 16), Integer.parseInt(code[3..4], 16), Integer.parseInt(code[5..6], 16))
    }

    /** center : le centre de la scène. */
    List<Number> getCenter() {
        Integer line = callerLine()
        requireScene('center', line)
        [sceneModel.width / 2, sceneModel.height / 2]
    }

    // --- vérifications communes ---

    private void requireScene(String what, Integer line) {
        if (!sceneModel) {
            throw fail('E-SCENE-03', "${what} avant scene : déclarez la scène en premier", line)
        }
    }

    private static void checkArgs(String fn, Map args, List<String> allowed, List<String> required, Integer line) {
        String unknown = args.keySet().find { !(it in allowed) }
        if (unknown != null) {
            throw fail('E-ARG-01', "argument inconnu '${unknown}' pour ${fn} (attendus : ${allowed.join(', ')})", line)
        }
        String missing = required.find { !args.containsKey(it) }
        if (missing != null) {
            throw fail('E-ARG-01', "argument obligatoire manquant '${missing}' pour ${fn}", line)
        }
    }

    private static int intArg(String fn, String name, Object value, int min, int max, Integer line) {
        if (!(value instanceof Integer)) {
            throw fail('E-TYPE-01', "'${name}' de ${fn} attend un entier, reçu ${value}", line)
        }
        int v = value as int
        if (v < min || v > max) {
            throw fail('E-RANGE-01', "'${name}' de ${fn} doit être entre ${min} et ${max}, reçu ${v}", line)
        }
        v
    }

    private static Color colorArg(String fn, String name, Object value, Integer line) {
        if (!(value instanceof Color)) {
            throw fail('E-TYPE-01', "'${name}' de ${fn} attend une couleur (ex. hex('#1D9E75')), reçu ${value}", line)
        }
        value as Color
    }

    private static List<Number> pointArg(String fn, String name, Object value, Integer line) {
        if (!(value instanceof List) || (value as List).size() != 2 || !(value as List).every { it instanceof Number }) {
            throw fail('E-POINT-01', "'${name}' de ${fn} attend un point [x, y], reçu ${value}", line)
        }
        value as List<Number>
    }

    private static MotionError fail(String code, String message, Integer line) {
        new MotionError(Diagnostic.error(code, message, line))
    }

    /** Ligne du script utilisateur qui a appelé le vocabulaire, lue dans la pile d'appels. */
    static Integer callerLine() {
        StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE).walk { frames ->
            frames.filter { f -> MotionScript.isAssignableFrom(f.declaringClass) && f.declaringClass != MotionScript }
                  .map { f -> f.lineNumber }
                  .findFirst()
                  .orElse(null)
        }
    }
}
