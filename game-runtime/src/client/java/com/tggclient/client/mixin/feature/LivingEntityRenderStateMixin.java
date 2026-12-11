package com.tggclient.client.mixin.feature;

import com.tggclient.client.control.feature.ChatBubbles;
import com.tggclient.client.control.platform.MobFillState;
import com.tggclient.client.control.platform.NametagState;
import java.util.List;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Room on a living thing's render state for Mob Overlay's fill ({@link MobFillState}), Nametags' chat bubbles
 * ({@link NametagState}), Health Indicators' hearts, the entity itself for Animations, and whether its elytra is drawn as its
 * TGGClient Store cape ({@link com.tggclient.client.control.platform.CapeWingsState}).
 */
@Mixin(LivingEntityRenderState.class)
abstract class LivingEntityRenderStateMixin implements MobFillState, NametagState, com.tggclient.client.control.platform.Mc263HealthIndicators.Health,
	com.tggclient.client.control.platform.EntityRef, com.tggclient.client.control.platform.CapeWingsState {
	@Unique
	private net.minecraft.world.entity.@Nullable LivingEntity tgg$entity;
	@Unique
	private boolean tgg$capeWings;

	@Override
	public boolean tgg$capeWings() {
		return tgg$capeWings;
	}

	@Override
	public void tgg$capeWings(boolean capeWings) {
		tgg$capeWings = capeWings;
	}

	@Override
	public net.minecraft.world.entity.@Nullable LivingEntity tgg$entity() {
		return tgg$entity;
	}

	@Override
	public void tgg$entity(net.minecraft.world.entity.@Nullable LivingEntity entity) {
		tgg$entity = entity;
	}

	@Unique
	private boolean tgg$healthShown;
	@Unique
	private float tgg$health;
	@Unique
	private float tgg$maxHealth;
	@Unique
	private float tgg$absorption;

	@Override
	public boolean tgg$healthShown() {
		return tgg$healthShown;
	}

	@Override
	public void tgg$health(boolean shown, float health, float maxHealth, float absorption) {
		tgg$healthShown = shown;
		tgg$health = health;
		tgg$maxHealth = maxHealth;
		tgg$absorption = absorption;
	}

	@Override
	public float tgg$healthValue() {
		return tgg$health;
	}

	@Override
	public float tgg$maxHealth() {
		return tgg$maxHealth;
	}

	@Override
	public float tgg$absorption() {
		return tgg$absorption;
	}

	@Unique
	private int tgg$fill;
	@Unique
	private List<ChatBubbles.Line> tgg$bubbles = List.of();
	@Unique
	private @Nullable Vec3 tgg$bubbleAt;

	@Override
	public List<ChatBubbles.Line> tgg$bubbles() {
		return tgg$bubbles;
	}

	@Override
	public @Nullable Vec3 tgg$bubbleAt() {
		return tgg$bubbleAt;
	}

	@Override
	public void tgg$bubbles(List<ChatBubbles.Line> lines, @Nullable Vec3 at) {
		tgg$bubbles = lines;
		tgg$bubbleAt = at;
	}

	@Override
	public int tgg$fill() {
		return tgg$fill;
	}

	@Override
	public void tgg$fill(int argb) {
		tgg$fill = argb;
	}
}
