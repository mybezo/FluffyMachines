package io.ncbpfluffybear.fluffymachines.machines;

import io.ncbpfluffybear.fluffymachines.utils.SpeedHook;
import com.xzavier0722.mc.plugin.slimefun4.storage.controller.SlimefunBlockData;
import com.xzavier0722.mc.plugin.slimefun4.storage.util.StorageCacheUtils;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.core.attributes.EnergyNetComponent;
import io.github.thebusybiscuit.slimefun4.core.attributes.RecipeDisplayItem;
import io.github.thebusybiscuit.slimefun4.core.handlers.BlockBreakHandler;
import io.github.thebusybiscuit.slimefun4.core.networks.energy.EnergyNetComponentType;
import io.github.thebusybiscuit.slimefun4.implementation.SlimefunItems;
import io.github.thebusybiscuit.slimefun4.implementation.handlers.SimpleBlockBreakHandler;
import io.github.thebusybiscuit.slimefun4.libraries.dough.blocks.BlockPosition;
import io.github.thebusybiscuit.slimefun4.libraries.dough.collections.Pair;
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack;
import io.github.thebusybiscuit.slimefun4.utils.ChestMenuUtils;
import io.github.thebusybiscuit.slimefun4.utils.SlimefunUtils;
import io.ncbpfluffybear.fluffymachines.compressed.Compressible;
import io.ncbpfluffybear.fluffymachines.compressed.CompressedUtils;
import io.ncbpfluffybear.fluffymachines.utils.Utils;
import me.mrCookieSlime.Slimefun.Objects.handlers.BlockTicker;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset;
import me.mrCookieSlime.Slimefun.api.inventory.DirtyChestMenu;
import me.mrCookieSlime.Slimefun.api.item_transport.ItemTransportFlow;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A machine that constructs ingots
 * out of its raw materials
 *
 * @author NCBPFluffyBear
 */
public class SmartFactory extends SlimefunItem implements EnergyNetComponent, RecipeDisplayItem, Compressible {

    private static final int[] BORDER = new int[] {5, 6, 7, 8, 41, 42, 44, 50, 51, 52, 53};
    private static final int[] BORDER_IN = new int[] {0, 1, 2, 3, 4, 9, 13, 18, 22, 27, 31, 36, 40, 45, 46, 47, 48, 49};
    private static final int[] BORDER_OUT = new int[] {14, 15, 16, 17, 23, 26, 32, 33, 34, 35};
    private static final int[] COAL_SLOTS = new int[] {10, 11, 12};
    private static final int[] MISC_SLOTS = new int[] {19, 20, 21, 28, 29, 30, 37, 38, 39};
    private static final int[] INPUT_SLOTS = new int[] {10, 11, 12, 19, 20, 21, 28, 29, 30, 37, 38, 39};
    private static final int PROGRESS_SLOT = 42;
    public static final int RECIPE_SLOT = 43;
    private static final ItemStack PROGRESS_ITEM = new CustomItemStack(Material.FLINT_AND_STEEL, "&aProgress");

    private static final Map<BlockPosition, Integer> progress = new HashMap<>();
    private static final int PROCESS_TIME_TICKS = 10; // "Number of seconds", except 1 Slimefun "second" = 1.6 IRL seconds

    private static final List<SlimefunItemStack> ACCEPTED_ITEMS = new ArrayList<>(Arrays.asList(
        SlimefunItems.BILLON_INGOT, SlimefunItems.SOLDER_INGOT, SlimefunItems.NICKEL_INGOT,
        SlimefunItems.COBALT_INGOT, SlimefunItems.DURALUMIN_INGOT, SlimefunItems.BRONZE_INGOT,
        SlimefunItems.BRASS_INGOT, SlimefunItems.ALUMINUM_BRASS_INGOT, SlimefunItems.STEEL_INGOT,
        SlimefunItems.DAMASCUS_STEEL_INGOT, SlimefunItems.ALUMINUM_BRONZE_INGOT,
        SlimefunItems.CORINTHIAN_BRONZE_INGOT, SlimefunItems.GILDED_IRON, SlimefunItems.REDSTONE_ALLOY,
        SlimefunItems.HARDENED_METAL_INGOT, SlimefunItems.REINFORCED_ALLOY_INGOT, SlimefunItems.FERROSILICON,
        SlimefunItems.ELECTRO_MAGNET, SlimefunItems.ELECTRIC_MOTOR, SlimefunItems.HEATING_COIL,
        SlimefunItems.SYNTHETIC_EMERALD, SlimefunItems.GOLD_4K, SlimefunItems.GOLD_6K, SlimefunItems.GOLD_8K,
        SlimefunItems.GOLD_10K, SlimefunItems.GOLD_12K, SlimefunItems.GOLD_14K, SlimefunItems.GOLD_16K,
        SlimefunItems.GOLD_18K, SlimefunItems.GOLD_20K, SlimefunItems.GOLD_22K, SlimefunItems.GOLD_24K
    ));

    // Hidden recipes for items that can use magma blocks instead of netherrack. Must exist in ACCEPTED_ITEMS as well
    private static final List<SlimefunItemStack> MAGMA_ALTERNATIVES = new ArrayList<>(Arrays.asList(
            SlimefunItems.ELECTRO_MAGNET, SlimefunItems.ELECTRIC_MOTOR, SlimefunItems.HEATING_COIL
    ));

    private final Map<SlimefunItem, List<ItemStack[]>> ITEM_RECIPES = new HashMap<>(); // Items may have multiple recipe variations

    private final int multiplier;

    public SmartFactory(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        this(itemGroup, item, recipeType, recipe, 1);
    }

    /**
     * @param multiplier how many machines are combined into this one (1 for the normal machine)
     */
    public SmartFactory(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe, int multiplier) {
        super(itemGroup, item, recipeType, recipe);
        this.multiplier = multiplier;

        // compressed machines follow their original machine and are not listed on their own
        if (multiplier <= 1) {
            SpeedHook.register(getId());
        }

        for (SlimefunItemStack sfItem : ACCEPTED_ITEMS) {
            List<ItemStack[]> variationList = new ArrayList<>();
            variationList.add(collectRawRecipe(sfItem.getItem()));
            ITEM_RECIPES.put(sfItem.getItem(), variationList);
        }

        for (SlimefunItemStack alternative : MAGMA_ALTERNATIVES) {
            ItemStack[] original = ITEM_RECIPES.get(alternative.getItem()).get(0);
            ItemStack[] variation = new ItemStack[original.length];
            for (int i = 0; i < original.length; i++) {
                if (original[i].getType() == Material.NETHERRACK && original[i].getAmount() % 16 == 0) {
                    variation[i] = new ItemStack(Material.MAGMA_BLOCK, original[i].getAmount() / 16);
                } else {
                    variation[i] = original[i].clone();
                }
            }

            List<ItemStack[]> variations = ITEM_RECIPES.get(alternative.getItem());
            variations.add(variation);
        }

        buildPreset();
        addItemHandler(onBreak());
    }

    private void buildPreset() {
        new BlockMenuPreset(this.getId(), CompressedUtils.name("&cSmart Factory", multiplier)) {
            @Override
            public void init() {
                ChestMenuUtils.drawBackground(this, BORDER);
                Utils.createBorder(this, ChestMenuUtils.getInputSlotTexture(), BORDER_IN);
                Utils.createBorder(this, ChestMenuUtils.getOutputSlotTexture(), BORDER_OUT);
                this.addItem(PROGRESS_SLOT, PROGRESS_ITEM);
                this.addItem(9, new CustomItemStack(Material.BLACK_STAINED_GLASS_PANE, "&7Coal Slots",
                    "&eThis row is reserved for coal for cargo."
                ));
                this.addItem(18, new CustomItemStack(Material.YELLOW_STAINED_GLASS_PANE, "&bMisc Slots",
                    "&eThe remaining rows accept any item from cargo.", "&eCargo will only refill existing stacks", "&eand will not fill empty slots"
                ));
                this.addMenuClickHandler(RECIPE_SLOT, ChestMenuUtils.getEmptyClickHandler());
            }

            @Override
            public boolean canOpen(@Nonnull Block b, @Nonnull Player p) {
                return Utils.canOpen(b, p);
            }

            @Override
            public void newInstance(@Nonnull BlockMenu menu, @Nonnull Block b) {
                SlimefunItem recipe = SlimefunItem.getByItem(menu.getItemInSlot(RECIPE_SLOT));

                if (recipe == null) {
                    menu.replaceExistingItem(RECIPE_SLOT, new CustomItemStack(Material.BARRIER, "&bRecipe",
                        "&cSneak and Right Click the factory", "&cwith a supported resource to set the recipe"
                    ));
                } else {
                    menu.replaceExistingItem(RECIPE_SLOT, getDisplayItem(recipe, getRecipeDisplays()));
                }
            }

            @Override
            public int[] getSlotsAccessedByItemTransport(ItemTransportFlow flow) {
                return new int[0];
            }

            // Only allow finishing stack
            @Override
            public int[] getSlotsAccessedByItemTransport(DirtyChestMenu menu, ItemTransportFlow flow, ItemStack item) {
                if (flow == ItemTransportFlow.WITHDRAW) {
                    return getOutputSlots();
                }

                if (item.getType() == Material.COAL) {
                    return COAL_SLOTS;
                }

                List<Integer> slots = new ArrayList<>();
                for (int slot : MISC_SLOTS) {
                    if (menu.getItemInSlot(slot) != null) {
                        slots.add(slot);
                    }
                }

                slots.sort(compareSlots(menu));

                int[] array = new int[slots.size()];

                for (int i = 0; i < slots.size(); i++) {
                    array[i] = slots.get(i);
                }

                return array;
            }
        };
    }

    private BlockBreakHandler onBreak() {
        return new SimpleBlockBreakHandler() {

            @Override
            public void onBlockBreak(@Nonnull Block b) {
                BlockMenu inv = StorageCacheUtils.getMenu(b.getLocation());

                if (inv != null) {
                    inv.dropItems(b.getLocation(), getInputSlots());
                    inv.dropItems(b.getLocation(), getOutputSlots());
                }

                progress.remove(new BlockPosition(b.getWorld(), b.getX(), b.getY(), b.getZ()));
            }

        };
    }

    @Override
    public void preRegister() {
        addItemHandler(new BlockTicker() {

            @Override
            public void tick(Block b, SlimefunItem sf, SlimefunBlockData data) {
                SmartFactory.this.tick(b);
            }

            @Override
            public boolean isSynchronized() {
                return false;
            }
        });
    }

    protected void tick(Block b) {
        if (isCompressed()) {
            compressedTick(b);
            return;
        }

        // Check if power is sufficient (the energy per tick follows the speed)
        if (getCharge(b.getLocation()) < getTickEnergy()) {
            return;
        }

        BlockMenu inv = StorageCacheUtils.getMenu(b.getLocation());
        final BlockPosition pos = new BlockPosition(b.getWorld(), b.getX(), b.getY(), b.getZ()); // Used to log progress since we have progress bar
        int currentProgress = progress.getOrDefault(pos, 0); // Get current progress from map

        // Check if we are ready to send the output
        HashMap<Integer, Integer> ingredients = getIngredientSlots(inv);
        if (ingredients == null) {
            resetProgress(pos, inv);
            return;
        }

        // Countdown progress
        if (currentProgress < getProcessTicks()) {
            progress.put(pos, ++currentProgress);

            ChestMenuUtils.updateProgressbar(inv, PROGRESS_SLOT, getProcessTicks() - currentProgress,
                    getProcessTicks(), PROGRESS_ITEM);

            removeCharge(b.getLocation(), getTickEnergy());
            return;
        }

        craft(b);

        // Consume items
        for (Map.Entry<Integer, Integer> ingredient : ingredients.entrySet()) {
            inv.consumeItem(ingredient.getKey(), ingredient.getValue());
        }

        resetProgress(pos, inv);
    }

    private HashMap<Integer, Integer> getIngredientSlots(BlockMenu inv) {
        SlimefunItem key = SlimefunItem.getByItem(inv.getItemInSlot(RECIPE_SLOT));
        if (key == null) {
            return null;
        }

        if (!inv.fits(key.getItem(), getOutputSlots())) {
            return null;
        }

        HashMap<Integer, Integer> ingredientSlots = new HashMap<>();

        for (ItemStack[] variation : ITEM_RECIPES.get(key)) {
            boolean validVariation = true;
            for (ItemStack recipeItem : variation) {
                boolean exists = false;

                for (int slot : getInputSlots()) {
                    ItemStack slotItem = inv.getItemInSlot(slot);

                    // Match item and amount
                    if (slotItem != null && SlimefunUtils.isItemSimilar(recipeItem, slotItem, true, false)) {
                        if (recipeItem.getType() == Material.COAL) {
                            if (slotItem.getAmount() < recipeItem.getAmount()) {
                                continue; // Don't leave 1 for coal
                            }
                        } else if (slotItem.getAmount() < recipeItem.getAmount() + 1) {
                            continue; // Make sure misc items have 1 item left
                        }

                        exists = true;
                        ingredientSlots.put(slot, recipeItem.getAmount()); // Save slots and amounts of ingredients
                        break;
                    }
                }

                if (!exists) {
                    ingredientSlots.clear();
                    validVariation = false;
                    break; // Next variation
                }
            }

            if (validVariation) return ingredientSlots;
        }

        return null;
    }

    /**
     * Same speed as the normal factory, but every finished progress produces up to {@code multiplier} items.
     * The amount is limited by the ingredients (taken from any input slots), the output space and the energy,
     * and energy is only used for that amount.
     */
    private void compressedTick(Block b) {
        int energyPerItem = getTickEnergy();
        int charge = getCharge(b.getLocation());
        if (charge < energyPerItem) {
            return;
        }

        BlockMenu inv = StorageCacheUtils.getMenu(b.getLocation());
        final BlockPosition pos = new BlockPosition(b.getWorld(), b.getX(), b.getY(), b.getZ());
        int currentProgress = progress.getOrDefault(pos, 0);

        SlimefunItem key = SlimefunItem.getByItem(inv.getItemInSlot(RECIPE_SLOT));
        List<ItemStack[]> variations = key == null ? null : ITEM_RECIPES.get(key);
        ItemStack[] variation = null;
        int amount = 0;

        if (variations != null) {
            for (ItemStack[] candidate : variations) {
                int available = countCraftable(inv, candidate);
                if (available > 0) {
                    variation = candidate;
                    amount = available;
                    break;
                }
            }
        }

        if (variation != null) {
            amount = CompressedUtils.affordable(charge, energyPerItem, Math.min(multiplier, amount));
            amount = CompressedUtils.maxFitting(inv, key.getItem(), amount, getOutputSlots());
        }

        if (variation == null || amount <= 0) {
            resetProgress(pos, inv);
            return;
        }

        // Countdown progress
        if (currentProgress < getProcessTicks()) {
            progress.put(pos, ++currentProgress);

            ChestMenuUtils.updateProgressbar(inv, PROGRESS_SLOT, getProcessTicks() - currentProgress,
                    getProcessTicks(), PROGRESS_ITEM);

            removeCharge(b.getLocation(), energyPerItem * amount);
            return;
        }

        CompressedUtils.pushInStacks(inv, key.getItem().clone(), amount, getOutputSlots());
        for (ItemStack recipeItem : variation) {
            consumeIngredient(inv, recipeItem, recipeItem.getAmount() * amount);
        }

        resetProgress(pos, inv);
    }

    /**
     * How many items the ingredients in all the input slots can make.
     * Misc items keep 1 in every slot as the template, coal can be used up.
     */
    private int countCraftable(BlockMenu inv, ItemStack[] variation) {
        int craftable = Integer.MAX_VALUE;
        for (ItemStack recipeItem : variation) {
            long usable = 0;
            for (int slot : getInputSlots()) {
                ItemStack slotItem = inv.getItemInSlot(slot);
                if (slotItem != null && SlimefunUtils.isItemSimilar(recipeItem, slotItem, true, false)) {
                    usable += getUsableAmount(recipeItem, slotItem);
                }
            }

            craftable = (int) Math.min(craftable, usable / recipeItem.getAmount());
            if (craftable == 0) {
                return 0;
            }
        }
        return craftable == Integer.MAX_VALUE ? 0 : craftable;
    }

    private void consumeIngredient(BlockMenu inv, ItemStack recipeItem, int needed) {
        for (int slot : getInputSlots()) {
            if (needed <= 0) {
                return;
            }

            ItemStack slotItem = inv.getItemInSlot(slot);
            if (slotItem != null && SlimefunUtils.isItemSimilar(recipeItem, slotItem, true, false)) {
                int taken = Math.min(needed, getUsableAmount(recipeItem, slotItem));
                if (taken > 0) {
                    inv.consumeItem(slot, taken);
                    needed -= taken;
                }
            }
        }
    }

    private static int getUsableAmount(ItemStack recipeItem, ItemStack slotItem) {
        return recipeItem.getType() == Material.COAL ? slotItem.getAmount() : slotItem.getAmount() - 1;
    }

    private void craft(Block b) {
        BlockMenu menu = StorageCacheUtils.getMenu(b.getLocation());
        SlimefunItem key = SlimefunItem.getByItem(menu.getItemInSlot(RECIPE_SLOT));
        menu.pushItem(key.getItem().clone(), getOutputSlots());
    }

    private void resetProgress(BlockPosition pos, BlockMenu inv) {
        // Reset progress
        progress.put(pos, 0);
        ChestMenuUtils.updateProgressbar(inv, PROGRESS_SLOT, getProcessTicks(),
            getProcessTicks(), PROGRESS_ITEM);
    }

    private ItemStack[] collectRawRecipe(SlimefunItem key) {
        Pair<HashMap<Material, Integer>, HashMap<SlimefunItem, Integer>> ingredients = reduceRecipe(key);
        ItemStack[] rawRecipe = new ItemStack[ingredients.getFirstValue().size() + ingredients.getSecondValue().size()];

        int index = 0;

        for (Map.Entry<Material, Integer> materialEntry : ingredients.getFirstValue().entrySet()) {
            rawRecipe[index] = new ItemStack(materialEntry.getKey(), materialEntry.getValue());
            index++;
        }

        for (Map.Entry<SlimefunItem, Integer> sfItemEntry : ingredients.getSecondValue().entrySet()) {
            rawRecipe[index] = new CustomItemStack(sfItemEntry.getKey().getItem(), sfItemEntry.getValue());
            index++;
        }

        return rawRecipe;
    }

    /**
     * Calculates required materials for an item
     * Important: please manually test each added recipe
     */
    private Pair<HashMap<Material, Integer>, HashMap<SlimefunItem, Integer>> reduceRecipe(SlimefunItem key) {
        HashMap<Material, Integer> rawVanilla = new HashMap<>();
        HashMap<SlimefunItem, Integer> rawSlimefun = new HashMap<>();

        ItemStack[] recipe = key.getRecipe();
        if (key == SlimefunItems.COPPER_WIRE.getItem()) {
            recipe = new SlimefunItemStack[] {SlimefunItems.COPPER_DUST};
        }

        for (ItemStack item : recipe) {
            if (item == null) {
                continue;
            }
            if (!isReduced(item)) {
                // Recursively add reduced recipe until all vanilla
                Pair<HashMap<Material, Integer>, HashMap<SlimefunItem, Integer>> reduced = reduceRecipe(SlimefunItem.getByItem(item));
                reduced.getFirstValue().forEach((recipeItem, amt) -> {
                    rawVanilla.put(recipeItem, rawVanilla.getOrDefault(recipeItem, 0) + amt * item.getAmount());
                });

                reduced.getSecondValue().forEach((recipeItem, amt) -> {
                    rawSlimefun.put(recipeItem, rawSlimefun.getOrDefault(recipeItem, 0) + amt * item.getAmount());
                });
            } else {
                if (item instanceof SlimefunItemStack) {
                    rawSlimefun.put(SlimefunItem.getByItem(item), rawSlimefun.getOrDefault(SlimefunItem.getByItem(item), 0) + item.getAmount());
                } else {
                    // Replace some vanilla items
                    switch (item.getType()) {
                        case IRON_INGOT:
                            rawSlimefun.put(SlimefunItems.IRON_DUST.getItem(), rawSlimefun.getOrDefault(SlimefunItems.IRON_DUST.getItem(), 0) + item.getAmount());
                            break;
                        case QUARTZ_BLOCK:
                            rawVanilla.put(Material.QUARTZ, rawVanilla.getOrDefault(Material.QUARTZ, 0) + item.getAmount() * 4);
                            break;
                        case REDSTONE_BLOCK:
                            rawVanilla.put(Material.REDSTONE, rawVanilla.getOrDefault(Material.REDSTONE, 0) + item.getAmount() * 9);
                            break;
                        default:
                            rawVanilla.put(item.getType(), rawVanilla.getOrDefault(item.getType(), 0) + item.getAmount());
                    }
                }
            }
        }

        return new Pair<>(rawVanilla, rawSlimefun);
    }

    /**
     * Checks if the item is a vanilla item or a dust
     */
    private boolean isReduced(ItemStack test) {
        SlimefunItem sfTest = SlimefunItem.getByItem(test);

        return sfTest == null || sfTest.getId().endsWith("_DUST");
    }

    /**
     * Adds the selection instructions onto display recipe
     */
    public static ItemStack getDisplayItem(SlimefunItem key, List<ItemStack> displayRecipes) {
        ItemStack item = displayRecipes.get(ACCEPTED_ITEMS.indexOf(key.getItem())).clone(); // Get item with ingredients
        ItemMeta displayMeta = item.getItemMeta();

        List<String> lore = displayMeta.getLore();
        lore.add("");
        lore.add(Utils.color("&eSneak and Right Click the factory with a"));
        lore.add(Utils.color("&ecompatible resource to change the recipe"));

        displayMeta.setLore(lore);
        item.setItemMeta(displayMeta);

        return item;
    }

    @Nonnull
    @Override
    public List<ItemStack> getDisplayRecipes() {
        List<ItemStack> recipes = getRecipeDisplays();
        if (!isCompressed()) {
            return recipes;
        }

        List<ItemStack> withInfo = new ArrayList<>(CompressedUtils.displayRecipes(multiplier));
        withInfo.addAll(recipes);
        return withInfo;
    }

    /**
     * The accepted resources with their raw ingredients, in the same order as {@link #getAcceptedItems()}.
     */
    @Nonnull
    public List<ItemStack> getRecipeDisplays() {
        List<ItemStack> recipes = new ArrayList<>();

        for (SlimefunItemStack sfStack : ACCEPTED_ITEMS) {
            ItemStack display = sfStack.clone();
            ItemMeta displayMeta = display.getItemMeta();

            List<String> lore = new ArrayList<>();
            // Display the first variation of the recipe to avoid clutter
            for (ItemStack item : ITEM_RECIPES.get(sfStack.getItem()).get(0)) {
                lore.add(Utils.color("&e" + item.getAmount() + "x " + Utils.getViewableName(item)));
            }

            if (ITEM_RECIPES.get(sfStack.getItem()).size() > 1) {
                lore.add("");
                lore.add(Utils.color("&7This recipe has a Magma Block alternative"));
            }

            displayMeta.setLore(lore);
            display.setItemMeta(displayMeta);
            recipes.add(display);

        }

        return recipes;
    }

    private Comparator<Integer> compareSlots(DirtyChestMenu menu) {
        return Comparator.comparingInt(slot -> menu.getItemInSlot(slot).getAmount());
    }

    public static int getEnergyConsumption() {
        return 1024;
    }

    public static int getEnergyCapacity() {
        return getEnergyConsumption() * 3;
    }

    private int[] getInputSlots() {
        return INPUT_SLOTS;
    }

    private int[] getOutputSlots() {
        return new int[] {24, 25};
    }

    public static List<SlimefunItemStack> getAcceptedItems() {
        return ACCEPTED_ITEMS;
    }

    @Nonnull
    @Override
    public EnergyNetComponentType getEnergyComponentType() {
        return EnergyNetComponentType.CONSUMER;
    }

    @Override
    public int getCapacity() {
        return CompressedUtils.scale(getEnergyCapacity(), multiplier);
    }

    @Override
    public int getMultiplier() {
        return multiplier;
    }

    /**
     * The id used for machine-speed.yml: compressed machines (<id>_X<multiplier>) use the original machine.
     */
    @Nonnull
    public String getSpeedId() {
        return multiplier > 1 ? getId().replaceFirst("_X" + multiplier + "$", "") : getId();
    }

    /**
     * The ticks of one process after the speed of machine-speed.yml (PROCESS_TIME_TICKS is the base).
     */
    private int getProcessTicks() {
        return SpeedHook.ticks(getSpeedId(), PROCESS_TIME_TICKS);
    }

    /**
     * The energy per tick of a process with the speed, so the energy of one product stays the same.
     */
    private int getTickEnergy() {
        return SpeedHook.scaleEnergy(getSpeedId(), getEnergyConsumption(), getCapacity());
    }
}
