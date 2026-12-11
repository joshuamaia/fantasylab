package br.com.fantasylab.application.usecase.seed;

import br.com.fantasylab.domain.enums.PlayerStatus;
import br.com.fantasylab.domain.enums.Position;
import br.com.fantasylab.domain.enums.Role;
import br.com.fantasylab.domain.model.Club;
import br.com.fantasylab.domain.model.Money;
import br.com.fantasylab.domain.model.Player;
import br.com.fantasylab.domain.model.PlayerAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Generates fully fictional demo data with a fixed seed: same input, same output.
 * No real clubs, players, crests or photos are used.
 */
public class DemoDataFactory {

    public record ClubSeed(String name, String shortName, String city, String primary, String secondary,
                           String pattern, int tier) {
    }

    public record UserSeed(String username, String password, String displayName, Role role, String teamName) {
    }

    public static final List<ClubSeed> CLUBS = List.of(
            new ClubSeed("Atlético Aurora", "AUR", "Aurora do Norte", "#E11D48", "#FFFFFF", "stripes", 1),
            new ClubSeed("Vale Verde FC", "VVF", "Vale Verde", "#15803D", "#F8FAFC", "halves", 1),
            new ClubSeed("Porto Celeste", "PCE", "Porto Celeste", "#38BDF8", "#0C2340", "sash", 1),
            new ClubSeed("Sporting Granito", "GRA", "Granitópolis", "#6B7280", "#F97316", "chevron", 2),
            new ClubSeed("União Ventania", "UVT", "Ventania", "#7C3AED", "#FACC15", "plain", 2),
            new ClubSeed("Real Cascata", "RCA", "Cascata", "#F8FAFC", "#1D4ED8", "hoops", 1),
            new ClubSeed("Estrela do Sul", "EDS", "Campos do Sul", "#B91C1C", "#111827", "quarters", 2),
            new ClubSeed("Ferroviário Vulcano", "FVU", "Vulcano", "#EA580C", "#1F2937", "stripes", 3),
            new ClubSeed("Maré Alta EC", "MAR", "Maré Alta", "#0D9488", "#FFFFFF", "cross", 3),
            new ClubSeed("Leões da Colina", "LDC", "Colina Dourada", "#CA8A04", "#111827", "halves", 2),
            new ClubSeed("Tubarões do Atlântico", "TUB", "Costa Azul", "#1E3A8A", "#22D3EE", "chevron", 2),
            new ClubSeed("Nova Esperança EC", "NES", "Nova Esperança", "#16A34A", "#FDE047", "sash", 3),
            new ClubSeed("Pioneiros da Serra", "PIO", "Serra Alta", "#78350F", "#FEF3C7", "plain", 3),
            new ClubSeed("Relâmpago AC", "REL", "Pedra Branca", "#FACC15", "#1E3A8A", "stripes", 2),
            new ClubSeed("Cometa Rubro", "COM", "Cometa", "#9F1239", "#FFFFFF", "hoops", 3),
            new ClubSeed("Guardiões do Cerrado", "GUC", "Cerrado Real", "#4D7C0F", "#E7E5E4", "quarters", 3),
            new ClubSeed("Inter Bruma", "IBR", "Bruma", "#111827", "#3B82F6", "stripes", 1),
            new ClubSeed("Fênix Metropolitana", "FEN", "Metrópole", "#F97316", "#7F1D1D", "cross", 2),
            new ClubSeed("Ondas FC", "OND", "Baía das Ondas", "#2563EB", "#FFFFFF", "hoops", 3),
            new ClubSeed("Titãs do Planalto", "TIT", "Planalto", "#7F1D1D", "#CBD5E1", "halves", 2));

    public static final List<UserSeed> USERS = List.of(
            new UserSeed("admin", "admin123", "Ana Administradora", Role.ADMIN, "Laboratório FC"),
            new UserSeed("demo", "demo123", "Diego Demonstração", Role.PLAYER, "Demolidores FC"),
            new UserSeed("maria", "fantasy123", "Maria Souza", Role.PLAYER, "Tsunami Azul"),
            new UserSeed("joao", "fantasy123", "João Pereira", Role.PLAYER, "Raio Verde EC"),
            new UserSeed("lucas", "fantasy123", "Lucas Almeida", Role.PLAYER, "Furacão da Serra"),
            new UserSeed("carla", "fantasy123", "Carla Mendes", Role.PLAYER, "Leoas do Cerrado"),
            new UserSeed("pedro", "fantasy123", "Pedro Rocha", Role.PLAYER, "Dínamo Pixel"),
            new UserSeed("julia", "fantasy123", "Júlia Costa", Role.PLAYER, "Estrela Cadente"),
            new UserSeed("rafael", "fantasy123", "Rafael Lima", Role.PLAYER, "Atlético Algoritmo"),
            new UserSeed("beatriz", "fantasy123", "Beatriz Nunes", Role.PLAYER, "Real Binário"));

    private static final String[] FIRST_NAMES = {
            "Lucas", "Rafael", "Bruno", "Gabriel", "Pedro", "Mateus", "Thiago", "Diego", "Felipe", "Gustavo",
            "Rodrigo", "André", "Caio", "Vinícius", "Leonardo", "Eduardo", "Marcelo", "Daniel", "Henrique", "Igor",
            "João", "Victor", "Samuel", "Renan", "Fábio", "Murilo", "Otávio", "Paulo", "Ricardo", "Sérgio",
            "Tiago", "Wesley", "Yuri", "Alan", "Breno", "César", "Davi", "Elias", "Fernando", "Hugo",
            "Ícaro", "Júlio", "Kauã", "Luan", "Miguel", "Nicolas", "Oscar", "Raul", "Saulo", "Teo",
            "Adrian", "Bastian", "Carlo", "Dario", "Emil", "Fabian", "Joaquim", "Kenzo", "Lorenzo", "Matías"};

    private static final String[] LAST_NAMES = {
            "Monteiro", "Torres", "Lima", "Martins", "Almeida", "Barbosa", "Cardoso", "Duarte", "Esteves", "Farias",
            "Gomes", "Hartmann", "Ibanez", "Jardim", "Klein", "Lacerda", "Machado", "Nogueira", "Oliveira", "Prado",
            "Queiroz", "Ramos", "Siqueira", "Teixeira", "Uchoa", "Valente", "Werneck", "Xavier", "Yamada", "Zanetti",
            "Arantes", "Brandão", "Correia", "Dantas", "Figueira", "Guedes", "Holanda", "Inácio", "Lobato", "Moura",
            "Novais", "Pacheco", "Rezende", "Salgado", "Tavares", "Vasconcelos", "Bittencourt", "Castelo", "Fontes",
            "Galvão", "Leal", "Medeiros", "Neves", "Pires", "Quintana", "Rocha", "Sampaio", "Toledo", "Vidal",
            "Aguiar", "Belmonte", "Coutinho", "Dorneles", "Ferraz", "Godinho", "Linhares", "Meireles", "Pimentel",
            "Serrano", "Vilela"};

    /** Squad template: position and shirt number (20 players per club). */
    private static final Object[][] SQUAD = {
            {Position.GOALKEEPER, 1}, {Position.GOALKEEPER, 12},
            {Position.FULLBACK, 2}, {Position.FULLBACK, 6}, {Position.FULLBACK, 13},
            {Position.DEFENDER, 3}, {Position.DEFENDER, 4}, {Position.DEFENDER, 14}, {Position.DEFENDER, 15},
            {Position.MIDFIELDER, 5}, {Position.MIDFIELDER, 8}, {Position.MIDFIELDER, 10},
            {Position.MIDFIELDER, 16}, {Position.MIDFIELDER, 17}, {Position.MIDFIELDER, 18},
            {Position.FORWARD, 7}, {Position.FORWARD, 9}, {Position.FORWARD, 11},
            {Position.FORWARD, 19}, {Position.FORWARD, 20}};

    private final Random random;
    private final Set<String> usedNames = new HashSet<>();

    public DemoDataFactory(long seed) {
        this.random = new Random(seed);
    }

    public List<Club> clubs() {
        return CLUBS.stream().map(c -> new Club(null, c.name(), c.shortName(), c.city(), c.primary(), c.secondary(),
                c.pattern())).toList();
    }

    /** 20 players for the given club. */
    public List<Player> players(Long clubId, int tier) {
        List<Player> result = new ArrayList<>();
        int base = switch (tier) {
            case 1 -> 66;
            case 2 -> 60;
            default -> 55;
        };
        for (Object[] slot : SQUAD) {
            Position position = (Position) slot[0];
            int shirt = (Integer) slot[1];
            boolean starter = shirt <= 11;
            int quality = base + (starter ? 6 : 0) + random.nextInt(14) - 4;
            PlayerAttributes attributes = attributes(position, quality);
            int overall = attributes.overall(position);
            BigDecimal price = BigDecimal.valueOf(Math.max(2.0, 2.0 + (overall - 50) * 0.40))
                    .setScale(1, RoundingMode.HALF_UP).setScale(Money.SCALE, RoundingMode.HALF_UP);
            PlayerStatus status = PlayerStatus.AVAILABLE;
            int statusRounds = 0;
            double roll = random.nextDouble();
            if (roll < 0.03) {
                status = PlayerStatus.INJURED;
                statusRounds = 1 + random.nextInt(3);
            } else if (roll < 0.07) {
                status = PlayerStatus.DOUBTFUL;
            } else if (roll < 0.08) {
                status = PlayerStatus.SUSPENDED;
                statusRounds = 1;
            }
            result.add(new Player(null, clubId, uniqueName(), position, 18 + random.nextInt(18), shirt, price, price,
                    Money.ZERO, Money.ZERO, Money.ZERO, 0, status, statusRounds, random.nextInt(1_000_000),
                    attributes, null));
        }
        return result;
    }

    private PlayerAttributes attributes(Position position, int q) {
        int attack, defense, creativity, finishing, goalkeeping;
        switch (position) {
            case GOALKEEPER -> {
                attack = v(20); defense = v(q - 5); creativity = v(30); finishing = v(15); goalkeeping = v(q + 6);
            }
            case FULLBACK -> {
                attack = v(q - 4); defense = v(q + 2); creativity = v(q - 6); finishing = v(q - 20); goalkeeping = v(10);
            }
            case DEFENDER -> {
                attack = v(q - 18); defense = v(q + 6); creativity = v(q - 18); finishing = v(q - 25); goalkeeping = v(10);
            }
            case MIDFIELDER -> {
                attack = v(q - 2); defense = v(q - 8); creativity = v(q + 6); finishing = v(q - 8); goalkeeping = v(10);
            }
            default -> {
                attack = v(q + 4); defense = v(q - 30); creativity = v(q - 6); finishing = v(q + 6); goalkeeping = v(10);
            }
        }
        return new PlayerAttributes(attack, defense, creativity, v(q - 5), finishing, goalkeeping, v(q - 2));
    }

    private int v(int center) {
        int value = center + random.nextInt(11) - 5;
        return Math.max(5, Math.min(97, value));
    }

    private String uniqueName() {
        for (int attempt = 0; attempt < 1000; attempt++) {
            String name = FIRST_NAMES[random.nextInt(FIRST_NAMES.length)] + " "
                    + LAST_NAMES[random.nextInt(LAST_NAMES.length)];
            if (usedNames.add(name)) {
                return name;
            }
        }
        throw new IllegalStateException("Could not generate a unique player name");
    }
}
