package com.xyazh.kanake.block.blocks.praisealtar;

import com.xyazh.kanake.Kanake;
import com.xyazh.kanake.block.blocks.manatable.TileTableCoreMono;
import com.xyazh.kanake.block.blocks.manatable.TileTableMono;
import com.xyazh.kanake.recipes.analyzer.AnalyzerRecipe;
import com.xyazh.kanake.recipes.analyzer.AnalyzerRecipeManager;
import com.xyazh.kanake.recipes.praisealtar.PraiseAltarRecipe;
import com.xyazh.kanake.recipes.praisealtar.PraiseAltarRecipeManager;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Core tile of the praise altar.
 *
 * <p>The altar stores mana and seven praise values. A right-click either
 * extracts the output, inserts a concept item, or attempts one weighted
 * summon. The machine is server-authoritative; structure validation and all
 * changes happen on the server.</p>
 */
public class TilePraiseAltar extends TileTableCoreMono {
    public static final double MAX_MANA = 200000.0D;
    public static final double PEDESTAL_MANA_COST = 20.0D;
    public static final double CONCEPT_MANA_COST = 10.0D;
    public static final double NO_OUTPUT_WEIGHT = 10000.0D;

    private static final int EFFECT_NONE = 0;
    private static final int EFFECT_CONSUME = 1;
    private static final int EFFECT_SUMMON = 2;
    private static final String TAG_EFFECT_VERSION = "effectVersion";
    private static final String TAG_EFFECT_TYPE = "effectType";
    private static final String TAG_EFFECT_ITEMS = "effectItems";

    private final double[] praise = PraiseType.newValues();
    private final List<ItemStack> effectItems = new ArrayList<>();
    private int effectVersion = 0;
    private int effectType = EFFECT_NONE;
    private int clientEffectVersion = 0;

    public TilePraiseAltar() {
        super();
    }

    @Override
    public double getMaxManaStored() {
        return MAX_MANA;
    }

    @Override
    protected void selectWorkStatus() {
        // There is no continuous work cycle; right-click drives the altar.
    }

    @Override
    public boolean checkStruct() {
        if (this.world == null) {
            return false;
        }
        this.isInited = true;
        boolean valid = PraiseAltarStructure.isFormed(this.world, this.pos);
        this.isStructuralIntegrityS = valid;
        this.isStructuralIntegrityB = false;
        return valid;
    }

    @Override
    public LinkedList<TileTableMono> getSubTile() {
        LinkedList<TileTableMono> result = new LinkedList<>();
        if (this.world == null || !this.isInited || !this.isStructuralIntegrityS) {
            return result;
        }
        for (BlockPos offset : PraiseAltarStructure.PEDESTALS) {
            TileTableMono pedestal = PraiseAltarStructure.getPedestal(
                    this.world, this.pos.add(offset));
            if (pedestal != null) {
                result.add(pedestal);
            }
        }
        return result;
    }

    @Override
    public void setSubTile() {
        if (this.world == null || !this.isStructuralIntegrityS) {
            return;
        }
        for (TileTableMono pedestal : this.getSubTile()) {
            pedestal.coreBlockPos = this.pos;
        }
    }

    public void refreshStructure() {
        this.isInited = true;
        this.checkTime = 0;
        this.shouldSetSubBlock = true;
    }

    @Nonnull
    public double[] getPraiseValues() {
        return this.praise.clone();
    }

    public double getPraise(@Nonnull PraiseType type) {
        return this.praise[type.ordinal()];
    }

    private void addPraise(@Nonnull PraiseType type, double value) {
        if (value > 0.0D) {
            this.praise[type.ordinal()] += value;
        }
    }

    public boolean hasOutput() {
        return !this.getStackInSlot(0).isEmpty();
    }

    @Nonnull
    public ItemStack getOutput() {
        return this.getStackInSlot(0).copy();
    }

    private void setOutput(@Nonnull ItemStack stack) {
        this.itemStacks[0] = stack.copy();
        this.markDirty();
        this.onInvChanges();
    }

    private void clearOutput() {
        this.itemStacks[0] = ItemStack.EMPTY;
        this.markDirty();
        this.onInvChanges();
    }

    @Override
    public void readFromNBT(@Nonnull NBTTagCompound compound) {
        super.readFromNBT(compound);
        for (PraiseType type : PraiseType.values()) {
            this.praise[type.ordinal()] = Math.max(0.0D,
                    compound.getDouble(type.getNbtKey()));
        }
        this.effectVersion = compound.getInteger(TAG_EFFECT_VERSION);
        this.effectType = compound.getInteger(TAG_EFFECT_TYPE);
        this.effectItems.clear();
        NBTTagList effects = compound.getTagList(TAG_EFFECT_ITEMS,
                Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < effects.tagCount(); ++i) {
            ItemStack stack = new ItemStack(effects.getCompoundTagAt(i));
            if (!stack.isEmpty()) {
                this.effectItems.add(stack);
            }
        }
    }

    @Nonnull
    @Override
    public NBTTagCompound writeToNBT(@Nonnull NBTTagCompound compound) {
        super.writeToNBT(compound);
        for (PraiseType type : PraiseType.values()) {
            compound.setDouble(type.getNbtKey(), this.praise[type.ordinal()]);
        }
        compound.setInteger(TAG_EFFECT_VERSION, this.effectVersion);
        compound.setInteger(TAG_EFFECT_TYPE, this.effectType);
        NBTTagList effects = new NBTTagList();
        for (ItemStack stack : this.effectItems) {
            if (!stack.isEmpty()) {
                effects.appendTag(stack.writeToNBT(new NBTTagCompound()));
            }
        }
        compound.setTag(TAG_EFFECT_ITEMS, effects);
        return compound;
    }

    public boolean onActivated(@Nonnull EntityPlayer player, @Nonnull EnumHand hand) {
        if (this.world == null || this.world.isRemote) {
            return false;
        }

        if (this.hasOutput()) {
            this.takeOutput(player);
            return true;
        }
        // Pedestal items are the altar's fuel. Without them the altar does
        // not react at all; output extraction above remains available so a
        // successfully summoned item can never become stuck.
        if (!this.hasPedestalItems()) {
            return true;
        }
        if (!this.finishStruct()) {
            this.message(player, "message.praise_altar.invalid_structure");
            return false;
        }

        ItemStack held = player.getHeldItem(hand);
        PraiseType concept = PraiseType.byConceptItem(held);
        if (concept != null && !held.isEmpty()) {
            if (!this.consumeMana(CONCEPT_MANA_COST)) {
                this.message(player, "message.praise_altar.no_mana");
                return true;
            }
            held.shrink(1);
            if (held.isEmpty()) {
                player.setHeldItem(hand, ItemStack.EMPTY);
            }
            this.addPraise(concept, 1.0D);
            this.markDirty();
            this.world.playSound(null, this.pos, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP,
                    SoundCategory.BLOCKS, 0.5F, 1.4F);
            this.sendStatus(player);
            return true;
        }

        return this.attemptSummon(player);
    }

    private void takeOutput(@Nonnull EntityPlayer player) {
        ItemStack stack = this.getStackInSlot(0).copy();
        if (stack.isEmpty()) {
            return;
        }
        this.clearOutput();
        if (!player.inventory.addItemStackToInventory(stack)) {
            player.dropItem(stack, false);
        }
    }

    private boolean hasPedestalItems() {
        for (TileTableMono pedestal : this.getSubTile()) {
            if (!pedestal.getStackInSlot(0).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private boolean attemptSummon(@Nonnull EntityPlayer player) {
        if (!this.hasPedestalItems()) {
            return true;
        }
        List<PraiseAltarRecipe> eligible = new ArrayList<>();
        double totalWeight = NO_OUTPUT_WEIGHT;
        for (PraiseAltarRecipe recipe : PraiseAltarRecipeManager.getRecipes()) {
            double weight = recipe.getWeight(this.manaStored, this.praise);
            if (weight > 0.0D) {
                eligible.add(recipe);
                totalWeight += weight;
            }
        }

        double roll = this.world.rand.nextDouble() * totalWeight;
        if (roll >= NO_OUTPUT_WEIGHT) {
            roll -= NO_OUTPUT_WEIGHT;
            for (PraiseAltarRecipe recipe : eligible) {
                double weight = recipe.getWeight(this.manaStored, this.praise);
                if (roll < weight) {
                    return this.summon(recipe);
                }
                roll -= weight;
            }
        }

        // No item was selected by the 10000-weight no-output option.
        this.absorbPedestals(player);
        return true;
    }

    private boolean summon(@Nonnull PraiseAltarRecipe recipe) {
        if (!this.consumeMana(recipe.getManaCost())) {
            return false;
        }
        double[] costs = recipe.getPraiseCosts();
        for (int i = 0; i < costs.length; ++i) {
            this.praise[i] = Math.max(0.0D, this.praise[i] - costs[i]);
        }
        // A successful summon also consumes the pedestal offerings.
        List<ItemStack> consumed = new ArrayList<>();
        for (TileTableMono pedestal : this.getSubTile()) {
            ItemStack stack = pedestal.getStackInSlot(0);
            if (!stack.isEmpty()) {
                consumed.add(stack.copy());
                pedestal.removeStackFromSlot(0);
            }
        }
        this.setOutput(recipe.getOutput());
        this.setEffect(EFFECT_SUMMON, consumed);
        this.world.playSound(null, this.pos, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE,
                SoundCategory.BLOCKS, 0.8F, 0.9F);
        return true;
    }

    private void absorbPedestals(@Nonnull EntityPlayer player) {
        double[] gains = PraiseType.newValues();
        List<ItemStack> consumedItems = new ArrayList<>();
        boolean consumed = false;
        for (TileTableMono pedestal : this.getSubTile()) {
            ItemStack stack = pedestal.getStackInSlot(0);
            if (stack.isEmpty()) {
                continue;
            }
            if (!this.consumeMana(PEDESTAL_MANA_COST)) {
                break;
            }
            consumedItems.add(stack.copy());
            pedestal.removeStackFromSlot(0);
            double[] itemGains = PraiseType.newValues();
            boolean found = this.collectItemPraise(stack, 0,
                    new HashSet<String>(), itemGains);
            if (!found) {
                for (int i = 0; i < itemGains.length; ++i) {
                    itemGains[i] = 0.05D;
                }
            }
            int count = Math.max(1, stack.getCount());
            for (int i = 0; i < gains.length; ++i) {
                gains[i] += itemGains[i] * count;
            }
            consumed = true;
        }

        if (consumed) {
            for (int i = 0; i < this.praise.length; ++i) {
                this.praise[i] += gains[i];
            }
            this.markDirty();
            this.world.playSound(null, this.pos, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE,
                    SoundCategory.BLOCKS, 0.5F, 0.7F);
            this.setEffect(EFFECT_CONSUME, consumedItems);
            this.sendStatus(player);
        }
    }

    private boolean consumeMana(double amount) {
        if (amount <= 0.0D) {
            return true;
        }
        if (this.manaStored + 0.000001D < amount) {
            return false;
        }
        this.manaStored = Math.max(0.0D, this.manaStored - amount);
        this.markManaDirty();
        return true;
    }

    private void message(@Nonnull EntityPlayer player, String key) {
        player.sendStatusMessage(new TextComponentTranslation(key), true);
    }

    private void sendStatus(@Nonnull EntityPlayer player) {
        player.sendStatusMessage(new TextComponentTranslation("message.praise_altar.status",
                format(this.praise[PraiseType.ICE.ordinal()]),
                format(this.praise[PraiseType.FIRE.ordinal()]),
                format(this.praise[PraiseType.SPEED.ordinal()]),
                format(this.praise[PraiseType.MAGIC.ordinal()]),
                format(this.praise[PraiseType.SPACETIME.ordinal()]),
                format(this.praise[PraiseType.QUANTITY.ordinal()]),
                format(this.praise[PraiseType.OPPOSITE.ordinal()])), true);
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }


    /**
     * Looks for concept-producing analyzer recipes on the item itself or
     * through up to three layers of workbench recipes.
     */
    private boolean collectItemPraise(@Nonnull ItemStack stack, int depth,
                                      @Nonnull Set<String> visited,
                                      @Nonnull double[] gains) {
        if (stack.isEmpty()) {
            return false;
        }
        String key = Item.getIdFromItem(stack.getItem()) + ":" + stack.getMetadata();
        if (!visited.add(key)) {
            return false;
        }

        AnalyzerRecipe analyzer = AnalyzerRecipeManager.find(stack);
        if (analyzer != null) {
            boolean found = false;
            Map<Item, Double> outputs = analyzer.getExpectedOutputs();
            for (Map.Entry<Item, Double> entry : outputs.entrySet()) {
                PraiseType type = PraiseType.byConceptItem(entry.getKey());
                if (type != null) {
                    gains[type.ordinal()] += entry.getValue();
                    found = true;
                }
            }
            if (found) {
                return true;
            }
        }

        if (depth >= 3) {
            return false;
        }

        boolean found = false;
        for (IRecipe recipe : ForgeRegistries.RECIPES.getValuesCollection()) {
            ItemStack result = recipe.getRecipeOutput();
            if (result.isEmpty() || !ItemStack.areItemsEqual(result, stack)) {
                continue;
            }
            for (Ingredient ingredient : recipe.getIngredients()) {
                for (ItemStack candidate : ingredient.getMatchingStacks()) {
                    if (!candidate.isEmpty()
                            && this.collectItemPraise(candidate, depth + 1, visited, gains)) {
                        found = true;
                    }
                }
            }
        }
        return found;
    }

    private void setEffect(int type, @Nonnull List<ItemStack> items) {
        this.effectType = type;
        this.effectItems.clear();
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                this.effectItems.add(stack.copy());
            }
        }
        ++this.effectVersion;
        this.markDirty();
        if (this.world != null && !this.world.isRemote) {
            IBlockState state = this.world.getBlockState(this.pos);
            this.world.notifyBlockUpdate(this.pos, state, state,
                    Constants.BlockFlags.SEND_TO_CLIENTS);
        }
    }

    private void spawnClientEffectIfNew() {
        if (this.world == null || !this.world.isRemote
                || this.effectVersion <= 0
                || this.effectVersion == this.clientEffectVersion) {
            return;
        }
        this.clientEffectVersion = this.effectVersion;
        if (this.effectType == EFFECT_SUMMON) {
            Kanake.proxy.spawnPraiseAltarSummonEffect(this.world, this.pos);
            Kanake.proxy.spawnPraiseAltarConsumeEffect(this.world, this.pos,
                    this.effectItems);
        } else if (this.effectType == EFFECT_CONSUME) {
            Kanake.proxy.spawnPraiseAltarConsumeEffect(this.world, this.pos,
                    this.effectItems);
        }
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(this.pos, 1,
                this.writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void onDataPacket(@Nonnull NetworkManager net,
                             @Nonnull SPacketUpdateTileEntity packet) {
        if (packet.getNbtCompound() != null) {
            this.readFromNBT(packet.getNbtCompound());
            this.spawnClientEffectIfNew();
        }
    }

    @Override
    public void handleUpdateTag(@Nonnull NBTTagCompound tag) {
        this.readFromNBT(tag);
        this.spawnClientEffectIfNew();
    }


    }
