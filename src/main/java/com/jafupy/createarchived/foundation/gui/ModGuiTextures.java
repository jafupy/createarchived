package com.jafupy.createarchived.foundation.gui;

import com.jafupy.createarchived.CreateArchived;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public enum ModGuiTextures {
  ACCESSOR_HEADER("archive_accessor", 16, 8, 224, 36),
  ACCESSOR_BODY("archive_accessor", 24, 56, 208, 20),
  ACCESSOR_PLAYER_INVENTORY("archive_accessor", 24, 84, 208, 101),
  ACCESSOR_SLOT("archive_accessor", 41, 197, 18, 18),
  ACCESSOR_NUMBERS("archive_accessor", 41, 187, 5, 7),
  ACCESSOR_SCROLL_TOP("archive_accessor", 104, 196, 5, 4),
  ACCESSOR_SCROLL_PAD("archive_accessor", 104, 200, 5, 1),
  ACCESSOR_SCROLL_MID("archive_accessor", 104, 201, 5, 9),
  ACCESSOR_SCROLL_BOT("archive_accessor", 104, 210, 5, 5);

  public final ResourceLocation location;
  private final int startX;
  private final int startY;
  private final int width;
  private final int height;

  ModGuiTextures(String name, int startX, int startY, int width, int height) {
    this.location = ResourceLocation.fromNamespaceAndPath(
      CreateArchived.MODID,
      "textures/gui/" + name + ".png"
    );
    this.startX = startX;
    this.startY = startY;
    this.width = width;
    this.height = height;
  }

  @OnlyIn(Dist.CLIENT)
  public void render(GuiGraphics graphics, int x, int y) {
    graphics.blit(location, x, y, startX, startY, width, height);
  }

  public int getWidth() {
    return width;
  }

  public int getHeight() {
    return height;
  }

  public int getStartX() {
    return startX;
  }

  public int getStartY() {
    return startY;
  }
}
