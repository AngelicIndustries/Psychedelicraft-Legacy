package ivorius.psychedelicraft.fluids;

import net.minecraft.util.StatCollector;

/**
 * What an alcoholic liquid is called in one of its states: the kind of drink (wine, brandy) and an optional
 * variant (young, aged). Ported from Sollace's Psychedelicraft.
 */
public final class DrinkType
{
    public static final DrinkType ROOT = of("");
    public static final DrinkType JUICE = of("juice");
    public static final DrinkType WORT = of("wort");
    public static final DrinkType VINEGAR = of("vinegar");
    public static final DrinkType BLAAND = of("blaand");
    public static final DrinkType ARKHI = of("arkhi");
    public static final DrinkType MEAD = of("mead");
    public static final DrinkType WINE = of("wine");
    public static final DrinkType BRANDY = of("brandy");
    public static final DrinkType CIDER = of("cider");
    public static final DrinkType POTEEN = of("poteen");
    public static final DrinkType GIN = of("gin");
    public static final DrinkType VODKA = of("vodka");
    public static final DrinkType WHISKEY = of("whiskey");
    public static final DrinkType WASH = of("wash");
    public static final DrinkType HALF_WASH = of("half_wash");
    public static final DrinkType BEER = of("beer");
    public static final DrinkType BASI = of("basi");
    public static final DrinkType RUM = of("rum");
    public static final DrinkType MEZCAL = of("mezcal");
    public static final DrinkType TEQUILA = of("tequila");
    public static final DrinkType KETCHUP = of("ketchup");

    public static final String YOUNG = "young";
    public static final String HARD = "hard";
    public static final String GREEN = "green";
    public static final String BITTER = "bitter";
    public static final String SWEET = "sweet";
    public static final String HALF_SWEET = "half_sweet";
    public static final String AGED = "aged";
    public static final String SLIGHTLY_AGED = "slightly_aged";
    public static final String WELL_AGED = "well_aged";
    public static final String WINE_VARIANT = "wine";
    public static final String BLANCO = "blanco";
    public static final String REPOSADO = "reposado";

    /** The drink's lang key part. Empty means the liquid's own name. */
    public final String name;
    /** Null when the drink has no variant. */
    public final String variant;

    private DrinkType(String name, String variant)
    {
        this.name = name;
        this.variant = variant;
    }

    public static DrinkType of(String name)
    {
        return new DrinkType(name, null);
    }

    public DrinkType withName(String name)
    {
        return new DrinkType(name, variant);
    }

    public DrinkType withVariant(String variant)
    {
        return new DrinkType(name, variant);
    }

    public boolean isVinegar()
    {
        return name.equals(VINEGAR.name);
    }

    /** Names this drink, made from the liquid called {@code fluidName}. */
    public String getLocalizedName(String fluidName)
    {
        String drink = name.isEmpty() ? fluidName : StatCollector.translateToLocalFormatted("psychedelicraft.alcohol.drink." + name, fluidName);
        return variant == null ? drink : StatCollector.translateToLocalFormatted("psychedelicraft.alcohol.drink.variant." + variant, drink);
    }

    /** Tells drinks apart, so two states with the same name count as one. */
    public String key()
    {
        return variant == null ? name : name + "." + variant;
    }
}
