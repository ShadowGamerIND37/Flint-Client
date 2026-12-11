package com.tggclient.client.mixin.feature;

import com.tggclient.client.control.platform.DroppedItemState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Room on the dropped item's render state for what Item Physics and 2D Items decided ({@link DroppedItemState}) and what Loot Beams
 * draws over it.
 */
@Mixin(ItemEntityRenderState.class)
abstract class ItemEntityRenderStateMixin implements DroppedItemState, com.tggclient.client.control.platform.LootBeamState {
	@Unique
	private com.tggclient.client.control.platform.Mc263LootBeams.@org.jspecify.annotations.Nullable Draw tgg$loot;

	@Override
	public com.tggclient.client.control.platform.Mc263LootBeams.@org.jspecify.annotations.Nullable Draw tgg$loot() {
		return tgg$loot;
	}

	@Override
	public void tgg$loot(com.tggclient.client.control.platform.Mc263LootBeams.@org.jspecify.annotations.Nullable Draw draw) {
		tgg$loot = draw;
	}

	@Unique
	private int tgg$mode;
	@Unique
	private float tgg$angle;
	@Unique
	private float tgg$yaw;
	@Unique
	private float tgg$scale = 1;
	@Unique
	private boolean tgg$hidden;

	@Override
	public float tgg$scale() {
		return tgg$scale;
	}

	@Override
	public void tgg$scale(float scale) {
		tgg$scale = scale;
	}

	@Override
	public boolean tgg$hidden() {
		return tgg$hidden;
	}

	@Override
	public void tgg$hidden(boolean hidden) {
		tgg$hidden = hidden;
	}

	@Override
	public int tgg$mode() {
		return tgg$mode;
	}

	@Override
	public void tgg$mode(int mode) {
		tgg$mode = mode;
	}

	@Override
	public float tgg$angle() {
		return tgg$angle;
	}

	@Override
	public float tgg$yaw() {
		return tgg$yaw;
	}

	@Override
	public void tgg$pose(float angle, float yaw) {
		tgg$angle = angle;
		tgg$yaw = yaw;
	}
}
