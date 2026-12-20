package net.kinggregv.blacklist.mixin;

import net.kinggregv.blacklist.Blacklist;
import net.kinggregv.blacklist.BlacklistClient;
import net.minecraft.client.multiplayer.resolver.ResolvedServerAddress;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.multiplayer.resolver.ServerNameResolver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Joining and the server list's ping both resolve the address here. A listed address (or one
 * under it) is refused before it's looked up, and a listed IP or redirect target after. This is
 * separate from Mojang's own check, so the Anarchy Mod doesn't undo it.
 */
@Mixin(ServerNameResolver.class)
abstract class ServerNameResolverMixin {
	@Inject(method = "resolveAddress", at = @At("HEAD"), cancellable = true)
	private void mcosBlacklist$byName(ServerAddress address, CallbackInfoReturnable<Optional<ResolvedServerAddress>> cir) {
		String reason = Blacklist.reason(address.getHost(), address.getPort());
		if (reason != null) {
			BlacklistClient.refused(address.getHost(), reason);
			cir.setReturnValue(Optional.empty());
		}
	}

	@Inject(method = "resolveAddress", at = @At("RETURN"), cancellable = true)
	private void mcosBlacklist$byIp(ServerAddress address, CallbackInfoReturnable<Optional<ResolvedServerAddress>> cir) {
		Optional<ResolvedServerAddress> resolved = cir.getReturnValue();
		if (resolved == null || resolved.isEmpty()) return;
		int port = resolved.get().getPort();
		String reason = Blacklist.reason(resolved.get().getHostIp(), port);
		if (reason == null) reason = Blacklist.reason(resolved.get().getHostName(), port);
		if (reason != null) {
			BlacklistClient.refused(address.getHost(), reason);
			cir.setReturnValue(Optional.empty());
		}
	}
}
