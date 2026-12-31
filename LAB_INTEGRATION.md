# Adding laboratory production

The finished products from [Sollace's Psychedelicraft](https://github.com/Sollace/Psychedelicraft) work in creative without machines. A lab PR can add production independently of the effects, creative tabs and renderer.

## Outputs

[`PSRegistryHandler.preInit`](src/main/java/ivorius/psychedelicraft/PSRegistryHandler.java) calls [`LabProducts.register()`](src/main/java/ivorius/psychedelicraft/items/LabProducts.java) on both sides. Use those handles after preInit. Keep registration independent of recipe settings so existing inventories and tanks still load.

| Item ID in the `psychedelicraft` namespace | Field on `LabProducts` |
| --- | --- |
| `crack_cocaine` | `crackCocaine` |
| `lsd_square` (LSA Blotter) | `lsdSquare` |
| `lsd_pill` (LSD Pill) | `lsdPill` |
| `methamphetamine_powder` | `crystalMeth` |
| `blue_methamphetamine_powder` | `blueCrystalMeth` |
| `ecstasy` | `ecstasy` |
| `heroin_powder` | `heroinPowder` |
| `morphine_tablet` | `morphineTablet` |

| Forge fluid name | Field on `LabProducts` |
| --- | --- |
| `psc_acid` | `acid` |
| `psc_morphine` | `morphine` |
| `psc_atropine` | `atropine` |
| `psc_ethanol` | `ethanol` |
| `psc_kava` | `kava` |
| `psc_morning_glory_extract` | `morningGloryExtract` |
| `psc_belladonna_extract` | `belladonnaExtract` |
| `psc_jimsonweed_extract` | `jimsonweedExtract` |

## Stacks and grades

Create fresh outputs with `new ItemStack(LabProducts.lsdPill)` or `new FluidStack(LabProducts.morphine, amount)`. Amounts are in mB.

Use `extract.stack(amount, grade)` for grades 0 through 2. Grade 0 has no tag. Grades 1 and 2 use the integer `distillation` in the fluid stack's NBT. Read the grade with `extract.stage(stack)`. The final fluid has its own ID, available as `extract.purified`. Preserve tags in tanks, containers, save data and recipe displays. Matching only the fluid ID would mix distinct grades.

## Integration checks

* Register production recipes after product registration. Keep server processing independent of client classes.
* Use the same enabled recipes for the machine and NEI recipes and usages. Show actual input and output grades, amounts and containers. Creative availability alone does not imply a recipe.
* For a new machine, check WAILA contents and progress against the server. Test a save and reload partway through a job, a full output tank and a disabled recipe.
