package com.tggclient.client.control.platform;

import com.tggclient.client.control.feature.ChatBubbles;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Room on a living thing's render state for Nametags' chat bubbles: the lines to show and where its nametag sits. */
public interface NametagState {
	List<ChatBubbles.Line> tgg$bubbles();

	@Nullable Vec3 tgg$bubbleAt();

	void tgg$bubbles(List<ChatBubbles.Line> lines, @Nullable Vec3 at);
}
