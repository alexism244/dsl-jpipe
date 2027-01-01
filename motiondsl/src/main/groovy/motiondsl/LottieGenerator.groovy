package motiondsl

import groovy.json.JsonOutput
import motiondsl.model.Circle
import motiondsl.model.Scene
import motiondsl.model.Visual

/** Traduit le modèle de domaine en JSON Lottie 5.7.0, lu par lottie-web. */
class LottieGenerator {

    String toJson(Scene scene) {
        JsonOutput.prettyPrint(JsonOutput.toJson(generate(scene)))
    }

    Map generate(Scene scene) {
        // Scène fixe : pas encore d'effet, donc une durée d'une seconde.
        int op = scene.fps
        List<Map> layers = []
        // Lottie dessine le premier calque au-dessus : le dernier élément placé vient en tête.
        scene.elements.reverse().each { layers << layer(it, op) }
        if (scene.background) {
            layers << [ddd: 0, ty: 1, nm: 'fond', sr: 1, ks: transform([scene.width / 2, scene.height / 2], [scene.width / 2, scene.height / 2]),
                       ao: 0, sw: scene.width, sh: scene.height, sc: scene.background.toHex(), ip: 0, op: op, st: 0, bm: 0]
        }
        layers.eachWithIndex { Map l, int i -> l.ind = i + 1 }
        [v: '5.7.0', fr: scene.fps, ip: 0, op: op, w: scene.width, h: scene.height, nm: 'motiondsl', ddd: 0,
         assets: [], layers: layers]
    }

    private Map layer(Visual element, int op) {
        [ddd: 0, ty: 4, nm: label(element), sr: 1, ks: transform(element.at, [0, 0]), ao: 0,
         shapes: [[ty: 'gr', nm: label(element), it: shapeItems(element) + [groupTransform()]]],
         ip: 0, op: op, st: 0, bm: 0]
    }

    private List<Map> shapeItems(Visual element) {
        if (element instanceof Circle) {
            Circle c = (Circle) element
            List<Map> items = [[ty: 'el', nm: 'ellipse', d: 1, p: fixed([0, 0]), s: fixed([c.radius * 2, c.radius * 2])]]
            if (c.fill) {
                items << [ty: 'fl', nm: 'remplissage', c: fixed(c.fill.toLottie()), o: fixed(100), r: 1]
            }
            return items
        }
        throw new IllegalArgumentException("élément non géré par le générateur : ${element.class.simpleName}")
    }

    private static String label(Visual element) {
        element.name ?: "${element.class.simpleName.toLowerCase()} l.${element.line}"
    }

    /** Transformation d'un calque : position, point d'ancrage, échelle, rotation, opacité. */
    private static Map transform(List<Number> position, List<Number> anchor) {
        [o: fixed(100), r: fixed(0), p: fixed(position + [0]), a: fixed(anchor + [0]), s: fixed([100, 100, 100])]
    }

    /** Transformation neutre, obligatoire en dernier dans un groupe de formes. */
    private static Map groupTransform() {
        [ty: 'tr', p: fixed([0, 0]), a: fixed([0, 0]), s: fixed([100, 100]), r: fixed(0), o: fixed(100),
         sk: fixed(0), sa: fixed(0)]
    }

    /** Propriété non animée. */
    private static Map fixed(Object value) {
        [a: 0, k: value]
    }
}
