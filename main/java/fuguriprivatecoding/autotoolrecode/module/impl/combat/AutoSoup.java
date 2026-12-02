package fuguriprivatecoding.autotoolrecode.module.impl.combat;

import fuguriprivatecoding.autotoolrecode.event.Event;
import fuguriprivatecoding.autotoolrecode.event.events.player.DropItemEvent;
import fuguriprivatecoding.autotoolrecode.event.events.player.LegitClickTimingEvent;
import fuguriprivatecoding.autotoolrecode.event.events.player.SwitchSlotEvent;
import fuguriprivatecoding.autotoolrecode.event.events.world.TickEvent;
import fuguriprivatecoding.autotoolrecode.module.Category;
import fuguriprivatecoding.autotoolrecode.module.Module;
import fuguriprivatecoding.autotoolrecode.module.ModuleInfo;
import fuguriprivatecoding.autotoolrecode.setting.impl.CheckBox;
import fuguriprivatecoding.autotoolrecode.setting.impl.DoubleSlider;
import fuguriprivatecoding.autotoolrecode.utils.player.inventory.InventoryUtils;
import fuguriprivatecoding.autotoolrecode.utils.time.StopWatch;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.init.Items;
import net.minecraft.item.ItemSoup;
import net.minecraft.item.ItemStack;

@ModuleInfo(name = "AutoSoup", category = Category.COMBAT, description = "Автоматический хил супами")
public class AutoSoup extends Module {

    final DoubleSlider health = new DoubleSlider("Health", this, 1, 20, 9, 1);

    final DoubleSlider useDelay = new DoubleSlider("UseDelay", this, 0, 20, 9, 1);
    final DoubleSlider dropDelay = new DoubleSlider("DropDelay", this, 0, 20, 9, 1);

    final CheckBox refill = new CheckBox("Refill", this, true);
    final DoubleSlider refillDelay = new DoubleSlider("RefillDelay", this, refill::isToggled, 0, 20, 9, 1);

    private final StopWatch refillTimer = new StopWatch();
    private final StopWatch useTimer = new StopWatch();
    private final StopWatch dropTimer = new StopWatch();
    private final StopWatch switchBackTimer = new StopWatch();

    private int soupUseTime = 0;
    private int soupDropTime = 0;
    private int refillTime = 0;
    private int switchBackTime = 0;

    private boolean eatingSoup = false;
    private boolean usedSoup = false;
    private boolean needSwitchBack = false;

    @Override
    public void onEvent(Event event) {
        if (mc.currentScreen == null) {
            if (event instanceof DropItemEvent) {
                if (eatingSoup && usedSoup && !needSwitchBack) {
                    if (dropTimer.reachedMS(soupDropTime * 50L)) {
                        mc.thePlayer.dropOneItem(mc.gameSettings.keyBindSprint.isKeyDown());

                        eatingSoup = false;
                        usedSoup = false;
                        needSwitchBack = true;
                        switchBackTime = useDelay.getRandomizedIntValue();
                        switchBackTimer.reset();
                    }
                }
            }

            if (event instanceof SwitchSlotEvent) {
                if (!eatingSoup && !needSwitchBack) {
                    int soupSlot = getSoupSlot();

                    if (soupSlot != -1 && mc.thePlayer.getHealth() < health.getRandomizedIntValue()) {
                        mc.thePlayer.inventory.currentItem = soupSlot;

                        eatingSoup = true;
                        usedSoup = false;

                        soupUseTime = useDelay.getRandomizedIntValue();
                        soupDropTime = dropDelay.getRandomizedIntValue();

                        useTimer.reset();
                        dropTimer.reset();
                    }
                }

                if (needSwitchBack && !eatingSoup && !usedSoup) {
                    if (switchBackTimer.reachedMS(switchBackTime * 50L)) {
                        mc.thePlayer.inventory.currentItem = mc.thePlayer.inventory.fakeCurrentItem;
                        needSwitchBack = false;
                    }
                }
            }

            if (event instanceof LegitClickTimingEvent) {
                if (eatingSoup && !usedSoup && !needSwitchBack) {
                    if (useTimer.reachedMS(soupUseTime * 50L)) {
                        mc.rightClickMouse();
                        usedSoup = true;
                        dropTimer.reset();
                    }
                }

                refillTimer.reset();
            }
        } else if (mc.currentScreen instanceof GuiInventory) {
            if (event instanceof TickEvent) {
                if (refill.isToggled() && refillTimer.reachedMS(refillTime * 50L)) {
                    for (int slot = InventoryUtils.EXCLUDE_ARMOR_BEGIN; slot < InventoryUtils.ONLY_HOT_BAR_BEGIN; slot++) {
                        final ItemStack stack = mc.thePlayer.inventoryContainer.getSlot(slot).getStack();

                        if (stack != null) {
                            if (stack.getItem() instanceof ItemSoup) {
                                for (int hotbarSlot = InventoryUtils.ONLY_HOT_BAR_BEGIN; hotbarSlot < 45; hotbarSlot++) {
                                    final ItemStack hotbarStack = mc.thePlayer.inventoryContainer.getSlot(hotbarSlot).getStack();

                                    if (hotbarStack == null) {
                                        mc.playerController.windowClick(mc.thePlayer.inventoryContainer.windowId, slot, 0, 1, mc.thePlayer);

                                        if (refillDelay.getRandomizedIntValue() != 0) {
                                            refillTime = refillDelay.getRandomizedIntValue();
                                            refillTimer.reset();
                                            return;
                                        }
                                    }
                                }
                            } else if (stack.getItem() == Items.bowl) {
                                mc.playerController.windowClick(mc.thePlayer.inventoryContainer.windowId, slot, 1, 4, mc.thePlayer);
                            }
                        }
                    }
                }
            }
        }
    }

    private int getSoupSlot() {
        int slot = -1;
        ItemStack heldItem = mc.thePlayer.getHeldItem();
        for (int i = 9; i > 0; --i) {
            final ItemStack itemStack = mc.thePlayer.inventory.mainInventory[i];
            if (itemStack != null && itemStack.getItem() instanceof ItemSoup) {
                if (heldItem != null && heldItem.getItem() instanceof ItemSoup) {
                    continue;
                }

                slot = i;
            }
        }
        return slot;
    }
}
