package com.tggclient.client.mixin.ncr;

import com.tggclient.client.control.platform.Mc263ChatSafety;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No Chat Reports: whether a saved server prevents chat reports, kept in servers.dat as the mod keeps it.
 *
 * <p>Adapted from No Chat Reports (Aizistral, WTFPL; META-INF/licenses/WTFPL-NoChatReports.txt).
 */
@Mixin(ServerData.class)
abstract class NcrServerDataMixin implements Mc263ChatSafety.ServerFlag {
	@Unique
	private boolean tgg$prevents;

	@Override
	public boolean tgg$preventsReports() {
		return tgg$prevents;
	}

	@Override
	public void tgg$setPreventsReports(boolean prevents) {
		tgg$prevents = prevents;
	}

	@Inject(method = "write", at = @At("RETURN"))
	private void tgg$write(CallbackInfoReturnable<CompoundTag> callback) {
		callback.getReturnValue().putBoolean("preventsChatReports", tgg$prevents);
	}

	@Inject(method = "read", at = @At("RETURN"))
	private static void tgg$read(CompoundTag tag, CallbackInfoReturnable<ServerData> callback) {
		if (callback.getReturnValue() instanceof Mc263ChatSafety.ServerFlag flag) {
			flag.tgg$setPreventsReports(tag.getBooleanOr("preventsChatReports", false));
		}
	}
}
