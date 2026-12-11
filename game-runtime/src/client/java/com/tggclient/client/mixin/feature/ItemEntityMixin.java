package com.tggclient.client.mixin.feature;

import com.tggclient.client.control.platform.DroppedItemMemory;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Item Physics' memory on a dropped item: when it landed and at which angle (client side only, never saved). */
@Mixin(ItemEntity.class)
abstract class ItemEntityMixin implements DroppedItemMemory {
	@Unique
	private float tgg$groundSince = -1;
	@Unique
	private float tgg$landAngle;

	@Override
	public float tgg$groundSince() {
		return tgg$groundSince;
	}

	@Override
	public float tgg$landAngle() {
		return tgg$landAngle;
	}

	@Override
	public void tgg$landed(float since, float angle) {
		tgg$groundSince = since;
		tgg$landAngle = angle;
	}
}
