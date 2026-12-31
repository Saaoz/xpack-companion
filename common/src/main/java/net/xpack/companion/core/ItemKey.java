package net.xpack.companion.core;

/**
 * Icône d'un objet : son identifiant, suivi de « @variante » quand le jeu range plusieurs objets sous un même
 * identifiant (1.7.10 et 1.12.2 : {@code gregtech:gt.metaitem.01@32700}). Sans variante, l'identifiant seul, comme
 * avant : les versions récentes du jeu n'en ont pas.
 */
public final class ItemKey {
    /** « N'importe quelle variante » du jeu (OreDictionary.WILDCARD_VALUE) : rien à préciser. */
    private static final int ANY = 32767;

    private ItemKey() {}

    public static String of(String id, long damage) {
        return id == null || damage <= 0 || damage >= ANY || id.indexOf('@') >= 0 ? id : id + "@" + damage;
    }

    /** L'identifiant de l'objet, sans sa variante. */
    public static String id(String key) {
        int at = at(key);
        return at < 0 ? key : key.substring(0, at);
    }

    /** La variante, 0 sans précision. */
    public static int damage(String key) {
        int at = at(key);
        return at < 0 ? 0 : Integer.parseInt(key.substring(at + 1));
    }

    private static int at(String key) {
        int at = key == null ? -1 : key.lastIndexOf('@');
        return at > 0 && key.substring(at + 1).matches("[1-9][0-9]{0,4}") ? at : -1;
    }
}
