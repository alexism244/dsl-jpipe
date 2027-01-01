package motiondsl.model

class Scene {
    int width
    int height
    int fps = 60
    /** Fond ; null = transparent. */
    Color background
    /** Ligne du script où la scène est déclarée. */
    Integer line
    /** Dans l'ordre où ils sont placés : le dernier placé est dessiné au-dessus. */
    List<Visual> elements = []
}
