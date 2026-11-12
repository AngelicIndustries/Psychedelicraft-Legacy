package ivorius.psychedelicraft.fluids;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The names of one alcoholic liquid's states, in order. The first one that matches names the drink. Ported from
 * Sollace's Psychedelicraft.
 */
public final class DrinkTypes
{
    public static final class Variant
    {
        public final DrinkType type;
        public final StatePredicate predicate;

        private Variant(DrinkType type, StatePredicate predicate)
        {
            this.type = type;
            this.predicate = predicate;
        }
    }

    private final List<Variant> variants = new ArrayList<>();

    private DrinkTypes() {}

    /** Starts with the name of the untouched liquid. */
    public static DrinkTypes builder(DrinkType base)
    {
        return new DrinkTypes().add(base, StatePredicate.BASE);
    }

    /** Starts with a wort of the given variant, like Bitter Wheat Hops Wort. */
    public static DrinkTypes builder(String wortVariant)
    {
        return builder(DrinkType.WORT.withVariant(wortVariant));
    }

    public DrinkTypes add(DrinkType type, StatePredicate predicate)
    {
        variants.add(new Variant(type, predicate));
        return this;
    }

    public DrinkTypes add(DrinkType type, StatePredicate.Builder predicate)
    {
        return add(type, predicate.build());
    }

    public DrinkTypes vinegar(DrinkType type)
    {
        return add(type, StatePredicate.VINEGAR);
    }

    public DrinkTypes firstFerment(DrinkType type)
    {
        return add(type, StatePredicate.FERMENTED_1);
    }

    public DrinkTypes secondFerment(DrinkType type)
    {
        return add(type, StatePredicate.FERMENTED_2);
    }

    public DrinkTypes distilled(DrinkType type)
    {
        return add(type, StatePredicate.FERMENTED_DISTILLED);
    }

    public DrinkTypes matured(DrinkType type)
    {
        return add(type, StatePredicate.FERMENTED_MATURED);
    }

    public DrinkTypes matureDistilled(DrinkType type)
    {
        return add(type, StatePredicate.FERMENTED_MATURED_DISTILLED);
    }

    public List<Variant> variants()
    {
        return Collections.unmodifiableList(variants);
    }

    public DrinkType find(int fermentation, int distillation, int maturation, boolean vinegar)
    {
        for (Variant variant : variants)
        {
            if (variant.predicate.test(fermentation, distillation, maturation, vinegar))
                return variant.type;
        }

        // Upstream falls back to the untouched liquid's name. A distilled drink aged afterwards keeps its distilled
        // name instead when the liquid has no name for that.
        if (distillation > 0 && maturation > 0)
            return find(fermentation, distillation, 0, vinegar);

        return variants.get(0).type;
    }
}
