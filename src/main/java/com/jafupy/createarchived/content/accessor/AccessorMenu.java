package com.jafupy.createarchived.content.accessor;

import com.jafupy.createarchived.content.uplink.NetworkUplinkBlockEntity;
import com.jafupy.createarchived.registry.ModItems;
import com.jafupy.createarchived.registry.ModMenus;
import com.jafupy.createarchived.storage.ArchiveNetworkSavedData;
import com.jafupy.createarchived.storage.ArchiveNetworkSavedData.ArchiveEntry;
import com.jafupy.createarchived.storage.NetworkLink;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public class AccessorMenu extends AbstractContainerMenu {

  public static final int NETWORK_SLOT_COUNT = 144;
  public static final String ARCHIVE_COUNT_KEY = "ArchiveCount";
  public static final int PANEL_WIDTH = 224;
  public static final int BODY_TEXTURE_X = 8;
  public static final int NETWORK_GRID_X = BODY_TEXTURE_X + 16;
  public static final int NETWORK_GRID_Y = 38;
  public static final int NETWORK_SLOT_SPACING = 20;
  public static final int PLAYER_INVENTORY_TEXTURE_X = 8;
  public static final int PLAYER_INVENTORY_TEXTURE_Y = 354;
  private static final int PLAYER_SLOT_X = PLAYER_INVENTORY_TEXTURE_X + 24;
  private static final int PLAYER_SLOT_Y = PLAYER_INVENTORY_TEXTURE_Y + 18;

  private final Inventory playerInventory;
  private final Container networkView = new SimpleContainer(NETWORK_SLOT_COUNT);
  private final UUID networkId;
  private final int accessorInventorySlot;
  private List<ArchiveEntry> visibleEntries = new ArrayList<>();
  private String searchQuery = "";
  private int scrollOffset;
  private int maxScrollRows;

  public AccessorMenu(
    int containerId,
    Inventory playerInventory,
    FriendlyByteBuf buffer
  ) {
    this(containerId, playerInventory, buffer.readUUID(), buffer.readInt());
  }

  public AccessorMenu(
    int containerId,
    Inventory playerInventory,
    UUID networkId,
    int accessorInventorySlot
  ) {
    super(ModMenus.ACCESSOR.get(), containerId);
    this.playerInventory = playerInventory;
    this.networkId = networkId;
    this.accessorInventorySlot = accessorInventorySlot;
    addDataSlot(
      new DataSlot() {
        @Override
        public int get() {
          return scrollOffset;
        }

        @Override
        public void set(int value) {
          scrollOffset = value;
        }
      }
    );
    addDataSlot(
      new DataSlot() {
        @Override
        public int get() {
          return maxScrollRows;
        }

        @Override
        public void set(int value) {
          maxScrollRows = value;
        }
      }
    );
    refreshNetworkView();

    for (int row = 0; row < 16; row++) {
      for (int column = 0; column < 9; column++) {
        addSlot(
          new NetworkSlot(
            networkView,
            row * 9 + column,
            NETWORK_GRID_X + column * NETWORK_SLOT_SPACING,
            NETWORK_GRID_Y + row * NETWORK_SLOT_SPACING
          )
        );
      }
    }

    for (int row = 0; row < 3; row++) {
      for (int column = 0; column < 9; column++) {
        addSlot(
          new Slot(
            playerInventory,
            column + row * 9 + 9,
            PLAYER_SLOT_X + column * 18,
            PLAYER_SLOT_Y + row * 18
          )
        );
      }
    }
    for (int column = 0; column < 9; column++) {
      addSlot(
        new Slot(
          playerInventory,
          column,
          PLAYER_SLOT_X + column * 18,
          PLAYER_SLOT_Y + 58
        )
      );
    }
  }

  @Override
  public void broadcastChanges() {
    refreshNetworkView();
    super.broadcastChanges();
  }

  @Override
  public void clicked(
    int slotId,
    int button,
    ClickType clickType,
    Player player
  ) {
    if (
      slotId >= 0 &&
      slotId < NETWORK_SLOT_COUNT &&
      player.level() instanceof ServerLevel serverLevel
    ) {
      handleNetworkClick(slotId, button, clickType, player, serverLevel);
      return;
    }
    super.clicked(slotId, button, clickType, player);
  }

  private void handleNetworkClick(
    int slotId,
    int button,
    ClickType clickType,
    Player player,
    ServerLevel level
  ) {
    if (!NetworkUplinkBlockEntity.isNetworkOnline(level, networkId)) {
      return;
    }

    if (clickType == ClickType.QUICK_MOVE) {
      if (slotId >= visibleEntries.size()) {
        return;
      }
      extractNetworkStackToPlayer(slotId, player, level);
      refreshNetworkView();
      return;
    }

    if (clickType != ClickType.PICKUP) {
      return;
    }

    if (!getCarried().isEmpty()) {
      insertCarriedIntoNetwork(button, level);
      refreshNetworkView();
      return;
    }

    if (slotId >= visibleEntries.size()) {
      return;
    }
    ArchiveEntry entry = visibleEntries.get(slotId);
    int amount = button == 1 ? 1 : entry.stack().getMaxStackSize();
    ItemStack extracted = ArchiveNetworkSavedData.get(level).extract(
      networkId,
      entry.stack(),
      amount
    );
    if (!extracted.isEmpty()) {
      if (player instanceof ServerPlayer serverPlayer) {
        ArchiveAccessorLinks.recordAccess(serverPlayer, entry.stack());
      }
      setCarried(extracted);
      refreshNetworkView();
    }
  }

  private void refreshNetworkView() {
    if (!(playerInventory.player.level() instanceof ServerLevel serverLevel)) {
      return;
    }
    List<ArchiveEntry> filteredEntries = ArchiveNetworkSavedData.get(
      serverLevel
    )
      .list(networkId)
      .stream()
      .filter(this::matchesSearch)
      .toList();
    maxScrollRows = Math.max(
      0,
      (int) Math.ceil(filteredEntries.size() / 9.0F) - (NETWORK_SLOT_COUNT / 9)
    );
    scrollOffset = Mth.clamp(scrollOffset, 0, maxScrollRows);

    int firstEntry = scrollOffset * 9;
    int lastEntry = Math.min(
      firstEntry + NETWORK_SLOT_COUNT,
      filteredEntries.size()
    );
    visibleEntries =
      firstEntry >= filteredEntries.size()
        ? List.of()
        : new ArrayList<>(filteredEntries.subList(firstEntry, lastEntry));

    for (int i = 0; i < NETWORK_SLOT_COUNT; i++) {
      networkView.setItem(i, ItemStack.EMPTY);
    }
    for (int i = 0; i < visibleEntries.size(); i++) {
      ArchiveEntry entry = visibleEntries.get(i);
      ItemStack displayStack = entry.stack().copyWithCount(1);
      CompoundTag displayData = displayStack
        .getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
        .copyTag();
      displayData.putLong(ARCHIVE_COUNT_KEY, entry.count());
      displayStack.set(DataComponents.CUSTOM_DATA, CustomData.of(displayData));
      networkView.setItem(i, displayStack);
    }
  }

  public void setView(String searchQuery, int scrollOffset) {
    this.searchQuery = searchQuery == null ? "" : searchQuery.trim();
    this.scrollOffset = scrollOffset;
    refreshNetworkView();
  }

  public String getSearchQuery() {
    return searchQuery;
  }

  public int getScrollOffset() {
    return scrollOffset;
  }

  public int getMaxScrollRows() {
    return maxScrollRows;
  }

  public void togglePin(int slotId, ServerPlayer player) {
    if (slotId < 0 || slotId >= visibleEntries.size()) {
      return;
    }
    ItemStack accessor = ArchiveAccessorLinks.getInventoryItem(
      player.getInventory(),
      accessorInventorySlot
    );
    if (
      !accessor.is(ModItems.ACCESSOR.get()) ||
      NetworkLink.get(accessor).filter(networkId::equals).isEmpty()
    ) {
      return;
    }
    AccessorPins.toggle(
      accessor,
      player.registryAccess(),
      visibleEntries.get(slotId).stack()
    );
    player.getInventory().setChanged();
  }

  private boolean matchesSearch(ArchiveEntry entry) {
    if (searchQuery.isBlank()) {
      return true;
    }

    boolean modSearch = searchQuery.startsWith("@");
    boolean tagSearch = searchQuery.startsWith("#");
    String value = (modSearch || tagSearch ? searchQuery.substring(1) : searchQuery).toLowerCase(Locale.ROOT);
    ItemStack stack = entry.stack();

    if (modSearch) {
      return BuiltInRegistries.ITEM.getKey(stack.getItem())
        .getNamespace()
        .toLowerCase(Locale.ROOT)
        .contains(value);
    }
    if (tagSearch) {
      return stack
        .getTags()
        .anyMatch(tag ->
          tag.location().toString().toLowerCase(Locale.ROOT).contains(value)
        );
    }
    return (
      stack
        .getHoverName()
        .getString()
        .toLowerCase(Locale.ROOT)
        .contains(value) ||
      BuiltInRegistries.ITEM.getKey(stack.getItem())
        .toString()
        .toLowerCase(Locale.ROOT)
        .contains(value)
    );
  }

  @Override
  public ItemStack quickMoveStack(Player player, int index) {
    if (
      index >= 0 &&
      index < NETWORK_SLOT_COUNT &&
      player.level() instanceof ServerLevel serverLevel
    ) {
      extractNetworkStackToPlayer(index, player, serverLevel);
      refreshNetworkView();
      return ItemStack.EMPTY;
    }
    if (index < 0 || index >= slots.size()) {
      return ItemStack.EMPTY;
    }
    if (player.level() instanceof ServerLevel serverLevel) {
      Slot slot = slots.get(index);
      ItemStack stack = slot.getItem();
      if (
        !stack.isEmpty() &&
        insertStackIntoNetwork(stack, stack.getCount(), serverLevel) > 0
      ) {
        slot.setChanged();
        refreshNetworkView();
      }
    }
    return ItemStack.EMPTY;
  }

  private void insertCarriedIntoNetwork(int button, ServerLevel level) {
    ItemStack carried = getCarried();
    if (carried.isEmpty()) {
      return;
    }
    int amount = button == 1 ? 1 : carried.getCount();
    insertStackIntoNetwork(carried, amount, level);
    if (carried.isEmpty()) {
      setCarried(ItemStack.EMPTY);
    }
  }

  private int insertStackIntoNetwork(
    ItemStack stack,
    int amount,
    ServerLevel level
  ) {
    if (
      stack.isEmpty() ||
      amount <= 0 ||
      !NetworkUplinkBlockEntity.isNetworkOnline(level, networkId)
    ) {
      return 0;
    }
    int inserted = ArchiveNetworkSavedData.get(level).insert(
      networkId,
      stack,
      Math.min(amount, stack.getCount())
    );
    if (inserted > 0) {
      stack.shrink(inserted);
    }
    return inserted;
  }

  private void extractNetworkStackToPlayer(
    int slotId,
    Player player,
    ServerLevel level
  ) {
    if (
      slotId < 0 ||
      slotId >= visibleEntries.size() ||
      !NetworkUplinkBlockEntity.isNetworkOnline(level, networkId)
    ) {
      return;
    }
    ArchiveEntry entry = visibleEntries.get(slotId);
    ItemStack extracted = ArchiveNetworkSavedData.get(level).extract(
      networkId,
      entry.stack(),
      entry.stack().getMaxStackSize()
    );
    if (!extracted.isEmpty()) {
      if (!player.getInventory().add(extracted)) {
        player.drop(extracted, false);
      }
      if (player instanceof ServerPlayer serverPlayer) {
        ArchiveAccessorLinks.recordAccess(serverPlayer, entry.stack());
      }
    }
  }

  @Override
  public boolean stillValid(Player player) {
    return true;
  }

  private static class NetworkSlot extends Slot {

    private NetworkSlot(Container container, int slot, int x, int y) {
      super(container, slot, x, y);
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
      return true;
    }

    @Override
    public boolean mayPickup(Player player) {
      return true;
    }

    @Override
    public boolean isFake() {
      return true;
    }
  }
}
