package motiondsl

import groovy.json.JsonSlurper
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.io.TempDir

import static org.junit.jupiter.api.Assertions.*

class MotionCompilerTest {

    static final File EXAMPLES = new File(System.getProperty('motiondsl.examples', 'examples'))

    private static Map lottie(String source) {
        MotionCompiler.Result r = new MotionCompiler().compile(source, 'test.motion.groovy')
        assertTrue(r.ok, r.diagnostics.join('\n'))
        (Map) new JsonSlurper().parseText(r.json)
    }

    @Test
    void 'le cercle de l exemple devient un calque de forme Lottie'() {
        MotionCompiler.Result r = new MotionCompiler().compile(new File(EXAMPLES, 'cercle.motion.groovy'))
        assertTrue(r.ok, r.diagnostics.join('\n'))
        Map json = (Map) new JsonSlurper().parseText(r.json)

        assertEquals(['5.7.0', 300, 200, 60, 0, 60], [json.v, json.w, json.h, json.fr, json.ip, json.op])
        assertEquals(1, json.layers.size())
        Map layer = json.layers[0]
        assertEquals(4, layer.ty)
        assertEquals([150, 100, 0], layer.ks.p.k)
        List items = layer.shapes[0].it
        assertEquals(['el', 'fl', 'tr'], items*.ty)
        assertEquals([80, 80], items[0].s.k)
        assertEquals([0.231d, 0.51d, 0.965d, 1d], items[1].c.k*.toDouble())
    }

    @Test
    void 'un fond devient un calque plein sous les elements'() {
        Map json = lottie("""scene width: 100, height: 50, fps: 30, background: hex('#FFFFFF')
place circle(radius: 10), at: [20, 20]""")
        assertEquals(30, json.fr)
        assertEquals([4, 1], json.layers*.ty)
        assertEquals([1, 2], json.layers*.ind)
        assertEquals('#ffffff', json.layers[1].sc)
        assertEquals(['el', 'tr'], json.layers[0].shapes[0].it*.ty)
    }

    @Test
    void 'le dernier element place est dessine au-dessus'() {
        Map json = lottie('''scene width: 100, height: 100
place circle(radius: 10), at: [10, 10]
place circle(radius: 20), at: [50, 50]''')
        assertEquals([[40, 40], [20, 20]], json.layers.collect { it.shapes[0].it[0].s.k })
    }

    @Test
    void 'un mot connu mal utilise n est pas un mot inconnu'() {
        MotionCompiler.Result r = new MotionCompiler().compile('scene width: 10, height: 10\nplace 42', 't.motion.groovy')
        assertEquals('t.motion.groovy:2:1: erreur E-TYPE-01 : arguments invalides pour \'place\'', r.diagnostics[0].format())
        r = new MotionCompiler().compile('scene width: 10, height: 10\nplace circle(radius: 1), at: centre', 't.motion.groovy')
        assertEquals('E-VOCAB-01', r.diagnostics[0].code)
    }

    /** Chaque fichier de examples/erreurs produit exactement le message de son .expected.txt. */
    @TestFactory
    List<DynamicTest> 'chaque fichier d erreur donne son diagnostic'() {
        File dir = new File(EXAMPLES, 'erreurs')
        List<File> files = dir.listFiles().findAll { it.name.endsWith('.motion.groovy') }.sort { it.name }
        assertFalse(files.empty)
        files.collect { File f ->
            DynamicTest.dynamicTest(f.name) {
                File expected = new File(dir, f.name.replace('.motion.groovy', '.expected.txt'))
                assertTrue(expected.file, "sortie attendue manquante : ${expected.name}")
                MotionCompiler.Result r = new MotionCompiler().compile(f)
                assertFalse(r.ok)
                String code = f.name.replace('.motion.groovy', '')
                assertEquals(code, r.diagnostics[0].code)
                assertEquals(expected.getText('UTF-8').trim().normalize(), r.diagnostics*.format().join('\n'))
            }
        }
    }

    @Test
    void 'motion build ecrit le JSON et motion check n ecrit rien'(@TempDir File tmp) {
        File source = new File(EXAMPLES, 'cercle.motion.groovy')
        def out = new ByteArrayOutputStream(), err = new ByteArrayOutputStream()

        assertEquals(0, Main.run(['build', source.path, '-o', tmp.path], new PrintStream(out), new PrintStream(err)))
        assertTrue(new File(tmp, 'cercle.json').file)

        assertEquals(0, Main.run(['check', source.path], new PrintStream(out), new PrintStream(err)))
        assertEquals(1, Main.run(['check', new File(EXAMPLES, 'erreurs/E-SCENE-01.motion.groovy').path],
                new PrintStream(out), new PrintStream(err)))
        assertEquals(2, Main.run(['lancer'], new PrintStream(out), new PrintStream(err)))
    }
}
