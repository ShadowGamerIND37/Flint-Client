package com.tggclient.client.control.platform;

/** What Item Physics remembers on an item entity (by mixin): when it landed, and at which angle. Client side only. */
public interface DroppedItemMemory {
	/** The age (ticks) it landed at, or -1 while it's in the air. */
	float tgg$groundSince();

	float tgg$landAngle();

	void tgg$landed(float since, float angle);
}
