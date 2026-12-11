package com.tggclient.client.compat.state;

import com.tggclient.client.control.platform.DroppedItemState;

/**
 * A dropped item's render state as TGGClient's features read it (see {@link EntityRenderState}), with the room the other lines
 * add by mixin ({@link DroppedItemState}).
 */
public class ItemEntityRenderState extends EntityRenderState implements DroppedItemState, com.tggclient.client.control.platform.LootBeamState {
	public final ItemStackRenderState item = new ItemStackRenderState();
	public float bobOffset;
	public int count;
	public int seed;

	private int mode;
	private float angle;
	private float yaw;
	private float scale = 1.0F;
	private boolean hidden;
	private com.tggclient.client.control.platform.Mc263LootBeams.@org.jspecify.annotations.Nullable Draw loot;

	@Override
	public com.tggclient.client.control.platform.Mc263LootBeams.@org.jspecify.annotations.Nullable Draw tgg$loot() {
		return loot;
	}

	@Override
	public void tgg$loot(com.tggclient.client.control.platform.Mc263LootBeams.@org.jspecify.annotations.Nullable Draw draw) {
		loot = draw;
	}

	@Override
	public int tgg$mode() {
		return mode;
	}

	@Override
	public void tgg$mode(int mode) {
		this.mode = mode;
	}

	@Override
	public float tgg$angle() {
		return angle;
	}

	@Override
	public float tgg$yaw() {
		return yaw;
	}

	@Override
	public void tgg$pose(float angle, float yaw) {
		this.angle = angle;
		this.yaw = yaw;
	}

	@Override
	public float tgg$scale() {
		return scale;
	}

	@Override
	public void tgg$scale(float scale) {
		this.scale = scale;
	}

	@Override
	public boolean tgg$hidden() {
		return hidden;
	}

	@Override
	public void tgg$hidden(boolean hidden) {
		this.hidden = hidden;
	}
}
