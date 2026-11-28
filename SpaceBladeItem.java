package dev.spaceblade.item;

import dev.spaceblade.server.AbilityHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class SpaceBladeItem extends SwordItem {
    private static final Tier TIER = new Tier() {
        public int getUses() { return 0; }
        public float getSpeed() { return 8.0f; }
        public float getAttackDamageBonus() { return 3.0f; }
        public int getLevel() { return 4; }
        public int getEnchantmentValue() { return 20; }
        public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
    };

    public SpaceBladeItem() {
        super(TIER, 3, -2.2f, new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
    }

    /** ПКМ — использовать выбранную в колесе способность. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack st = player.getItemInHand(hand);
        if (hand == InteractionHand.MAIN_HAND && !level.isClientSide && player instanceof ServerPlayer sp) {
            AbilityHandler.useSelected(sp);
        }
        return InteractionResultHolder.sidedSuccess(st, level.isClientSide());
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public boolean isFoil(ItemStack stack) { return false; }

    @Override
    public void appendHoverText(ItemStack s, @Nullable Level l, List<Component> tip, TooltipFlag f) {
        tip.add(Component.translatable("tooltip.spaceblade.skill1").withStyle(ChatFormatting.LIGHT_PURPLE));
        tip.add(Component.translatable("tooltip.spaceblade.skill2").withStyle(ChatFormatting.LIGHT_PURPLE));
        tip.add(Component.translatable("tooltip.spaceblade.skill3").withStyle(ChatFormatting.LIGHT_PURPLE));
        tip.add(Component.translatable("tooltip.spaceblade.passive").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
