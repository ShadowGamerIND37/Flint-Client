package com.tggclient.client.mixin.feature;

import com.tggclient.client.control.platform.CustomPart;
import com.tggclient.client.control.platform.PartDrawing;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 3D Skins and Wavy Capes: a model part with a drawing of TGGClient's draws it in place of its boxes. Drawn here, at the
 * part, rather than as boxes: Sodium replaces how boxes are drawn (from their sizes alone), not how parts are. Minecraft
 * 1.19.2's part takes its tint as four floats (its four-argument render passes white), handed to the drawing as one colour.
 */
@Mixin(ModelPart.class)
abstract class ModelPartDrawingMixin implements CustomPart {
	@Shadow
	public boolean visible;
	@Shadow
	public boolean skipDraw;
	@Shadow
	@Final
	private Map<String, ModelPart> children;
	@Unique
	private @Nullable PartDrawing tgg$drawing;

	@Shadow
	public abstract void translateAndRotate(PoseStack poseStack);

	@Override
	public void tgg$drawing(@Nullable PartDrawing drawing) {
		tgg$drawing = drawing;
	}

	@Override
	public @Nullable PartDrawing tgg$drawing() {
		return tgg$drawing;
	}

	@Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V", at = @At("HEAD"),
		cancellable = true)
	private void tgg$draw(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha,
		CallbackInfo callback) {
		PartDrawing drawing = tgg$drawing;
		if (drawing == null || !visible) {
			return;
		}
		callback.cancel();
		poseStack.pushPose();
		translateAndRotate(poseStack);
		if (!skipDraw) {
			drawing.draw(poseStack.last(), buffer, light, overlay, tgg$argb(red, green, blue, alpha));
		}
		for (ModelPart child : children.values()) {
			child.render(poseStack, buffer, light, overlay, red, green, blue, alpha);
		}
		poseStack.popPose();
	}

	/** The tint as one ARGB colour, each channel as later versions make it from a float (ARGB.colorFromFloat). */
	@Unique
	private static int tgg$argb(float red, float green, float blue, float alpha) {
		return tgg$channel(alpha) << 24 | tgg$channel(red) << 16 | tgg$channel(green) << 8 | tgg$channel(blue);
	}

	@Unique
	private static int tgg$channel(float value) {
		return Mth.clamp(Mth.floor(value * 255.0F), 0, 255);
	}
}
