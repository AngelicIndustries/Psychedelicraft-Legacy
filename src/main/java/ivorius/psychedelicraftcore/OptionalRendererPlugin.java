package ivorius.psychedelicraftcore;

import net.minecraft.launchwrapper.Launch;
import org.spongepowered.asm.lib.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/** Skip absent renderers before Mixin tries to resolve their target classes. */
public final class OptionalRendererPlugin implements IMixinConfigPlugin
{
    @Override
    public boolean shouldApplyMixin(String target, String mixin)
    {
        // FML's mod list is not ready here. Avoid loading any renderer before transformation.
        return !mixin.contains(".angelica.")
                || Launch.classLoader.getResource(target.replace('.', '/') + ".class") != null;
    }

    @Override
    public void onLoad(String mixinPackage) {}

    @Override
    public String getRefMapperConfig() { return null; }

    @Override
    public void acceptTargets(Set<String> mine, Set<String> others) {}

    @Override
    public List<String> getMixins() { return null; }

    @Override
    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}

    @Override
    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
