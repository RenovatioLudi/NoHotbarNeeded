package gtnhqol.nohotbarneeded.mixin;

//#if >=26.4
import net.minecraft.client.gui.components.inventory.SlotWidget;
//#endif
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
//#if <=26.3
import net.minecraft.world.inventory.Slot;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
//#if >=26.4
import org.spongepowered.asm.mixin.gen.Invoker;
//#endif

/**
 * Exposes the hovered slot and container origin on {@link AbstractContainerScreen} on Fabric and NeoForge (Forge 1.20.1
 * exposes {@code getSlotUnderMouse()}, {@code getGuiLeft()}, and {@code getGuiTop()} directly and excludes this mixin).
 */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {

    //#if <=26.3
    @Accessor("hoveredSlot")
    Slot nohotbarneeded$getHoveredSlot();
    //#else
    @Invoker("getHoveredSlot")
    SlotWidget nohotbarneeded$getHoveredSlotWidget();
    //#endif

    @Accessor("leftPos")
    int nohotbarneeded$getLeftPos();

    @Accessor("topPos")
    int nohotbarneeded$getTopPos();
}
