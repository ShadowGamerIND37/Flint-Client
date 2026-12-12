package com.tggclient.qa.legacy.mixin;

import java.util.List;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** A screen's input methods, called by QA steps as Minecraft would, and its buttons. */
@Mixin(Screen.class)
public interface ScreenAccessor {
	@Invoker("keyPressed")
	void tggclientqa$keyPressed(char chr, int key);

	@Invoker("mouseClicked")
	void tggclientqa$mouseClicked(int mouseX, int mouseY, int button);

	@Invoker("mouseReleased")
	void tggclientqa$mouseReleased(int mouseX, int mouseY, int button);

	@Invoker("mouseDragged")
	void tggclientqa$mouseDragged(int mouseX, int mouseY, int button, long duration);

	@Accessor("buttons")
	List<ButtonWidget> tggclientqa$buttons();
}
