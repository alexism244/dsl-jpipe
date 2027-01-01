package motiondsl

import groovy.transform.TypeChecked
import motiondsl.model.Scene
import org.codehaus.groovy.control.CompilerConfiguration
import org.codehaus.groovy.control.MultipleCompilationErrorsException
import org.codehaus.groovy.control.customizers.ASTTransformationCustomizer
import org.codehaus.groovy.control.customizers.ImportCustomizer
import org.codehaus.groovy.control.messages.SyntaxErrorMessage

/**
 * Chaîne complète : source -> (phase 1) compilation Groovy vérifiée -> (phase 2) exécution qui
 * construit le modèle -> génération du JSON Lottie. S'arrête à la première phase en erreur.
 */
class MotionCompiler {

    static class Result {
        List<Diagnostic> diagnostics = []
        Scene scene
        String json

        boolean isOk() { !diagnostics.any { it.error } }
    }

    Result compile(File file) {
        compile(file.getText('UTF-8'), file.name)
    }

    Result compile(String source, String fileName) {
        Result result = new Result()

        // Phase 1 : le script est du Groovy statique dont la classe de base est MotionScript.
        CompilerConfiguration conf = new CompilerConfiguration(sourceEncoding: 'UTF-8')
        conf.scriptBaseClass = MotionScript.name
        conf.addCompilationCustomizers(
                new ImportCustomizer().addStarImports('motiondsl.model'),
                new ASTTransformationCustomizer(TypeChecked))
        GroovyShell shell = new GroovyShell(MotionCompiler.classLoader, conf)
        MotionScript script
        try {
            script = (MotionScript) shell.parse(source, className(fileName))
        } catch (MultipleCompilationErrorsException e) {
            e.errorCollector.errors.each { msg ->
                Diagnostic d = msg instanceof SyntaxErrorMessage
                        ? fromGroovy(msg.cause.originalMessage, msg.cause.line, msg.cause.startColumn)
                        : Diagnostic.error('E-COMPIL-01', msg.toString())
                d.file = fileName
                result.diagnostics << d
            }
            return result
        }

        // Phase 2 : exécuter le script construit le modèle.
        try {
            script.run()
        } catch (MotionError e) {
            e.diagnostic.file = fileName
            result.diagnostics << e.diagnostic
            return result
        }
        if (!script.sceneModel) {
            result.diagnostics << new Diagnostic(code: 'E-SCENE-01', file: fileName,
                    message: 'aucune scène déclarée : ajoutez scene width: …, height: …')
            return result
        }

        result.scene = script.sceneModel
        result.json = new LottieGenerator().toJson(result.scene)
        result
    }

    /** Mots de premier niveau du DSL, cités quand un mot est inconnu. */
    static final List<String> VOCABULARY = ['scene', 'place', 'circle', 'hex', 'center']

    /**
     * Traduit un message de Groovy en message MotionDSL : un mot inconnu devient E-VOCAB-01,
     * le reste (syntaxe Groovy) reste E-COMPIL-01 avec le texte de Groovy.
     */
    private static Diagnostic fromGroovy(String message, int line, int column) {
        String text = message.replaceFirst(/^\[Static type checking\] - /, '').trim()
        def unknown = text =~ /^Cannot find matching method \S+#(\w+)\(|^The variable \[(\w+)\] is undeclared/
        if (unknown.find()) {
            String word = unknown.group(1) ?: unknown.group(2)
            if (word in VOCABULARY) {
                // mot connu, mais appelé avec des arguments qu'il n'accepte pas (ex. place 42)
                return Diagnostic.error('E-TYPE-01', "arguments invalides pour '${word}'", line, column)
            }
            return Diagnostic.error('E-VOCAB-01',
                    "mot inconnu '${word}' (vocabulaire : ${VOCABULARY.join(', ')})", line, column)
        }
        Diagnostic.error('E-COMPIL-01', text, line, column)
    }

    /** cercle.motion.groovy -> nom de classe valide, sans changer les numéros de ligne. */
    private static String className(String fileName) {
        'Motion_' + fileName.replaceAll(/\.motion\.groovy$|\.groovy$/, '').replaceAll(/\W/, '_')
    }
}
