package motiondsl

/**
 * Commande motion :
 *   motion check <fichier.motion.groovy>            vérifie et affiche les diagnostics
 *   motion build <fichier.motion.groovy> [-o dist]  écrit aussi le JSON Lottie
 * Code de sortie : 0 si tout va bien, 1 s'il y a une erreur, 2 si la commande est mal écrite.
 */
class Main {

    static void main(String[] args) {
        System.exit(run(args as List<String>, System.out, System.err))
    }

    static int run(List<String> args, PrintStream out, PrintStream err) {
        if (args.size() < 2 || !(args[0] in ['check', 'build'])) {
            err.println('usage : motion check <fichier.motion.groovy>')
            err.println('        motion build <fichier.motion.groovy> [-o dossier]')
            return 2
        }
        File source = new File(args[1])
        if (!source.file) {
            err.println("fichier introuvable : ${args[1]}")
            return 2
        }
        int o = args.indexOf('-o')
        File outDir = new File(o >= 0 && o + 1 < args.size() ? args[o + 1] : 'dist')

        MotionCompiler.Result result = new MotionCompiler().compile(source)
        result.diagnostics.each { err.println(it.format()) }
        if (!result.ok) {
            return 1
        }
        if (args[0] == 'build') {
            outDir.mkdirs()
            File target = new File(outDir, source.name.replaceAll(/\.motion\.groovy$|\.groovy$/, '') + '.json')
            target.setText(result.json, 'UTF-8')
            out.println("écrit : ${target.path}")
        } else {
            out.println("${source.name} : aucune erreur")
        }
        0
    }
}
