package ivorius.psychedelicraft.items;

import ivorius.psychedelicraft.entities.drugs.DrugInfluence;

/**
 * Created by lukas on 14.11.14.
 */
public class ItemCocainePowder extends ItemSnortable
{
    public ItemCocainePowder()
    {
        super(new DrugInfluence("Cocaine", 0, 0.002, 0.003, 0.35f));
    }
}
