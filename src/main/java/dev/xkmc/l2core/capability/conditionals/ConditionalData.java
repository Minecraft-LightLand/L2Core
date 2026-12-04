package dev.xkmc.l2core.capability.conditionals;

import dev.xkmc.l2core.capability.player.PlayerCapabilityTemplate;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import dev.xkmc.l2serial.util.Wrappers;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.function.Supplier;

@SerialClass
public class ConditionalData extends PlayerCapabilityTemplate<ConditionalData> {

	@SerialField
	public LinkedHashMap<TokenKey<?>, ConditionalToken> data = new LinkedHashMap<>();

	/**
	 * The map being ticked. New tokens are written to {@link #data} and merged back afterwards, so a
	 * token may add another token from its own tick without a concurrent modification.
	 */
	private LinkedHashMap<TokenKey<?>, ConditionalToken> copy = null;

	@Override
	public void onClone(Player player, boolean isWasDeath) {
		if (!isWasDeath) return;
		data.entrySet().removeIf(e -> !e.getValue().retainOnDeath(player));
	}

	public synchronized <T extends ConditionalToken> T getOrCreateData(TokenKey<T> setEffect, Supplier<T> fallback) {
		if (copy != null) {
			ConditionalToken existing = copy.get(setEffect);
			if (existing != null) return Wrappers.cast(existing);
		}
		return Wrappers.cast(data.computeIfAbsent(setEffect, k -> fallback.get()));
	}

	@Nullable
	public synchronized <T extends ConditionalToken> T getData(TokenKey<T> setEffect) {
		if (copy != null) {
			ConditionalToken existing = copy.get(setEffect);
			if (existing != null) return Wrappers.cast(existing);
		}
		return Wrappers.cast(data.get(setEffect));
	}

	@Override
	public synchronized void tick(Player player) {
		copy = data;
		data = new LinkedHashMap<>();
		copy.entrySet().removeIf(e -> e.getValue().tick(player));
		copy.putAll(data);
		data = copy;
		copy = null;
	}

	public synchronized boolean hasData(TokenKey<?> eff) {
		return copy != null && copy.containsKey(eff) || data.containsKey(eff);
	}

}
