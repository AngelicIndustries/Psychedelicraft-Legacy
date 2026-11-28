package ivorius.psychedelicraft.fluids;

/**
 * Which alcohol states a drink name covers: ranges of fermentations, distillations and maturations, and whether the
 * liquid has turned to vinegar. Ported from Sollace's Psychedelicraft.
 */
public final class StatePredicate
{
    public static final StatePredicate BASE = builder().vinegar(false).ferments(0).distills(0).maturation(0).build();
    public static final StatePredicate VINEGAR = builder().vinegar(true).build();
    public static final StatePredicate FERMENTED_1 = builder().vinegar(false).ferments(1).distills(0).maturation(0).build();
    public static final StatePredicate FERMENTED_2 = builder().vinegar(false).ferments(2).distills(0).maturation(0).build();
    public static final StatePredicate FERMENTED_DISTILLED = builder().vinegar(false).minFerments(1).minDistills(1).maturation(0).build();
    public static final StatePredicate FERMENTED_MATURED = builder().vinegar(false).minFerments(1).minMaturity(1).distills(0).build();
    public static final StatePredicate FERMENTED_MATURED_DISTILLED = builder().vinegar(false).minFerments(1).minMaturity(1).minDistills(1).build();

    /** Upper bounds are inclusive, and -1 means no upper bound. */
    public final int minFermentation, maxFermentation;
    public final int minDistillation, maxDistillation;
    public final int minMaturation, maxMaturation;
    /** Null matches both. */
    public final Boolean vinegar;

    private StatePredicate(Builder builder)
    {
        minFermentation = builder.minFermentation;
        maxFermentation = builder.maxFermentation;
        minDistillation = builder.minDistillation;
        maxDistillation = builder.maxDistillation;
        minMaturation = builder.minMaturation;
        maxMaturation = builder.maxMaturation;
        vinegar = builder.vinegar;
    }

    public boolean test(int fermentation, int distillation, int maturation, boolean vinegar)
    {
        return inRange(fermentation, minFermentation, maxFermentation)
                && inRange(distillation, minDistillation, maxDistillation)
                && inRange(maturation, minMaturation, maxMaturation)
                && (this.vinegar == null || this.vinegar == vinegar);
    }

    public boolean isVinegar()
    {
        return vinegar != null && vinegar;
    }

    /** The fewest fermentations that reach this state: vinegar needs all of them, aging or distilling at least one. */
    public int earliestFermentation(int fermentationSteps)
    {
        if (isVinegar())
            return fermentationSteps;
        return minDistillation > 0 || minMaturation > 0 ? Math.max(minFermentation, 1) : minFermentation;
    }

    private static boolean inRange(int value, int min, int max)
    {
        return value >= min && (max < 0 || value <= max);
    }

    public static Builder builder()
    {
        return new Builder();
    }

    public static final class Builder
    {
        private int minFermentation, maxFermentation = -1;
        private int minDistillation, maxDistillation = -1;
        private int minMaturation, maxMaturation = -1;
        private Boolean vinegar;

        public Builder ferments(int fermentation)
        {
            minFermentation = maxFermentation = fermentation;
            return this;
        }

        public Builder minFerments(int fermentation)
        {
            minFermentation = fermentation;
            maxFermentation = -1;
            return this;
        }

        public Builder distills(int distillation)
        {
            minDistillation = maxDistillation = distillation;
            return this;
        }

        public Builder minDistills(int distillation)
        {
            minDistillation = distillation;
            maxDistillation = -1;
            return this;
        }

        public Builder maturation(int maturation)
        {
            minMaturation = maxMaturation = maturation;
            return this;
        }

        public Builder minMaturity(int maturation)
        {
            minMaturation = maturation;
            maxMaturation = -1;
            return this;
        }

        public Builder vinegar(boolean vinegar)
        {
            this.vinegar = vinegar;
            return this;
        }

        public StatePredicate build()
        {
            return new StatePredicate(this);
        }
    }
}
