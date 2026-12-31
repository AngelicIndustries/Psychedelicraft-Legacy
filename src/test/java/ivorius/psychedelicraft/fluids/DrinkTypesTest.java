package ivorius.psychedelicraft.fluids;

import org.junit.Test;

import static org.junit.Assert.*;

public class DrinkTypesTest
{
    private static final DrinkTypes WINE = DrinkTypes.builder(DrinkType.JUICE)
            .vinegar(DrinkType.VINEGAR)
            .add(DrinkType.VINEGAR.withVariant(DrinkType.BITTER), StatePredicate.builder().vinegar(false).distills(0).minMaturity(16))
            .firstFerment(DrinkType.HALF_WASH)
            .secondFerment(DrinkType.WASH)
            .add(DrinkType.WINE.withVariant(DrinkType.AGED), StatePredicate.builder().vinegar(false).minFerments(1).distills(0).minMaturity(8))
            .matured(DrinkType.WINE.withVariant(DrinkType.YOUNG))
            .distilled(DrinkType.BRANDY);

    @Test
    public void namesFollowTheFirstMatchingState()
    {
        assertName(0, 0, 0, false, "juice", null);
        assertName(1, 0, 0, false, "half_wash", null);
        assertName(2, 0, 0, false, "wash", null);
        assertName(1, 0, 3, false, "wine", DrinkType.YOUNG);
        assertName(2, 0, 9, false, "wine", DrinkType.AGED);
        assertName(2, 0, 16, false, "vinegar", DrinkType.BITTER);
        assertName(2, 0, 0, true, "vinegar", null);
        assertName(1, 3, 0, false, "brandy", null);
        // Brandy aged afterwards keeps its name, since this liquid has no name for that.
        assertName(2, 2, 16, false, "brandy", null);
    }

    @Test
    public void everyNameIsReachedByItsEarliestState()
    {
        assertReachable(WINE);
        assertReachable(PSFluids.agaveDrinks());
        assertReachable(PSFluids.tomatoDrinks());
    }

    private static void assertReachable(DrinkTypes drinks)
    {
        for (DrinkTypes.Variant variant : drinks.variants())
        {
            StatePredicate state = variant.predicate;
            DrinkType found = drinks.find(state.earliestFermentation(2), state.minDistillation, state.minMaturation, state.isVinegar());
            assertSame(variant.type.key(), variant.type, found);
        }
    }

    @Test
    public void tequilaNeedsTwoDistillationsBeforeAging()
    {
        DrinkTypes agave = PSFluids.agaveDrinks();
        for (int fermented = 1; fermented <= 2; fermented++)
        {
            assertSame(DrinkType.MEZCAL, agave.find(fermented, 1, 0, false));
            assertSame(DrinkType.MEZCAL, agave.find(fermented, 1, 1, false));
            assertEquals("tequila.blanco", agave.find(fermented, 2, 0, false).key());
            assertEquals("tequila.reposado", agave.find(fermented, 2, 1, false).key());
            assertEquals("tequila.reposado", agave.find(fermented, 3, 8, false).key());
        }
        assertSame(DrinkType.VINEGAR, agave.find(2, 2, 1, true));
    }

    @Test
    public void tomatoBeerTurnsIntoKetchupOnlyWhenAcetified()
    {
        DrinkTypes tomato = PSFluids.tomatoDrinks();
        assertSame(DrinkType.JUICE, tomato.find(0, 0, 0, false));
        assertSame(DrinkType.HALF_WASH, tomato.find(1, 0, 0, false));
        assertSame(DrinkType.BEER, tomato.find(2, 0, 0, false));
        assertSame(DrinkType.KETCHUP, tomato.find(2, 0, 0, true));
        assertEquals("beer.aged", tomato.find(2, 0, 1, false).key());
        assertSame(DrinkType.VODKA, tomato.find(1, 1, 4, false));
        assertSame(DrinkType.MEAD, tomato.find(1, 1, 5, false));
        assertSame(DrinkType.VODKA, tomato.find(2, 2, 5, false));
        assertSame(DrinkType.WHISKEY, tomato.find(2, 2, 6, false));
        assertSame(DrinkType.KETCHUP, tomato.find(2, 2, 6, true));
    }

    @Test
    public void agingOrDistillingNeedsAFermentationAndVinegarNeedsAll()
    {
        assertEquals(1, StatePredicate.FERMENTED_MATURED.earliestFermentation(2));
        assertEquals(1, StatePredicate.FERMENTED_DISTILLED.earliestFermentation(2));
        assertEquals(1, StatePredicate.builder().minMaturity(16).build().earliestFermentation(2));
        assertEquals(2, StatePredicate.VINEGAR.earliestFermentation(2));
        assertEquals(0, StatePredicate.BASE.earliestFermentation(2));
    }

    private static void assertName(int fermentation, int distillation, int maturation, boolean vinegar, String name, String variant)
    {
        DrinkType type = WINE.find(fermentation, distillation, maturation, vinegar);
        assertEquals(name, type.name);
        assertEquals(variant, type.variant);
    }
}
