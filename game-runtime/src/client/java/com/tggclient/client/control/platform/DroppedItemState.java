package com.tggclient.client.control.platform;

/**
 * Fields TGGClient adds to Minecraft 26.3's item entity render state (by mixin): what Item Physics and 2D Items decided for
 * this frame's dropped item. Set when the state is extracted, read when it is submitted.
 */
public interface DroppedItemState {
	/** 0: vanilla. Bit 1: Item Physics. Bit 2: 2D item icon. Bit 4: 2D sprite (faces the camera). */
	int tgg$mode();

	void tgg$mode(int mode);

	/** Item Physics: the tumble angle about X (degrees) and the yaw (degrees). */
	float tgg$angle();

	float tgg$yaw();

	void tgg$pose(float angle, float yaw);

	/** UHC Overlay: how much bigger it is drawn (1: its size). */
	float tgg$scale();

	void tgg$scale(float scale);

	/** Item Despawn: hidden this frame (a flash). */
	boolean tgg$hidden();

	void tgg$hidden(boolean hidden);
}
