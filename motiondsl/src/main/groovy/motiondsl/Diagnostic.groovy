package motiondsl

/**
 * Un message du compilateur, dans les termes du DSL.
 * Format : fichier:ligne[:colonne]: erreur CODE : message
 */
class Diagnostic {
    String code
    String message
    boolean error = true
    String file
    Integer line
    Integer column

    static Diagnostic error(String code, String message, Integer line = null, Integer column = null) {
        new Diagnostic(code: code, message: message, line: line, column: column)
    }

    String format() {
        String where = [file, line, column].findAll { it != null }.join(':')
        "${where}: ${error ? 'erreur' : 'avertissement'} ${code} : ${message}"
    }

    String toString() { format() }
}
