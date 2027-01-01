package motiondsl.model

/** Élément visible placé dans la scène. */
abstract class Visual {
    /** Nom de l'élément ; null tant que le nom des éléments placés n'est pas capté (voir le journal). */
    String name
    /** Centre de l'élément, en pixels de la scène (origine en haut à gauche, y vers le bas). */
    List<Number> at = [0, 0]
    /** Ligne du script où l'élément est créé, pour les messages d'erreur. */
    Integer line
}
