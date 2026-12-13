package  com.vinicius.marveldexdestine.model;

/**
 * Enum que define os alinhamentos permitidos na Marvel-Dex.
 * Usar Enum impede que textos aleatórios ou inválidos sejam gravados no banco.
 */
public enum AlignmentType {
    HERO, // Herói (ex: Homem de Ferro, Homem-Aranha)
    VILLAIN, // Vilão (ex: Doutor Destino, Thanos)
    ANTI_HERO, // Anti-herói (ex: Venom, Justiceiro)
    COSMIC_ENTITY // Entidade Cósmica (ex: Galactus, Vigia)
}