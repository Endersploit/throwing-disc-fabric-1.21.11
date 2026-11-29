package com.noa.throwingdisc.test;

import com.noa.throwingdisc.ThrowingDiscEntity;
import com.noa.throwingdisc.ThrowingDiscMod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Hand;

/** Dev-only scripted in-client test: throws an iron disc at a pig in front of a stone wall and logs what happens. */
public class DiscClientTest implements ClientModInitializer {
	private int t = -1;

	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(this::tick);
	}

	private void cmd(MinecraftServer s, String c) {
		s.getCommandManager().parseAndExecute(s.getCommandSource().withSilent(), c);
	}

	private void shot(MinecraftClient c, String name) {
		ScreenshotRecorder.saveScreenshot(c.runDirectory, name + ".png", c.getFramebuffer(), 1, m -> { });
	}

	private void tick(MinecraftClient c) {
		if (c.player == null || c.world == null || c.getServer() == null) {
			return;
		}
		t++;
		MinecraftServer s = c.getServer();
		if (t == 60) {
			s.execute(() -> {
				cmd(s, "gamemode survival @p");
				cmd(s, "tp @p 0 -60 0 0 10");
				cmd(s, "fill -6 -60 12 6 -50 12 minecraft:stone");
				cmd(s, "kill @e[type=minecraft:pig]");
				cmd(s, "summon minecraft:pig 0 -60 5 {NoAI:1b,PersistenceRequired:1b}");
				cmd(s, "clear @p");
				cmd(s, "give @p throwing_disc:iron_throwing_disc");
			});
		}
		if (t == 100) {
			System.out.println("[DISCTEST] main hand before: " + c.player.getMainHandStack());
			shot(c, "00_before");
			c.interactionManager.interactItem(c.player, Hand.MAIN_HAND);
			c.player.swingHand(Hand.MAIN_HAND);
		}
		if (t > 100 && t <= 200) {
			int i = t - 100;
			var discs = c.world.getEntitiesByClass(ThrowingDiscEntity.class, c.player.getBoundingBox().expand(64), e -> true);
			System.out.println("[DISCTEST] i=" + i + " discs=" + discs.size()
				+ (discs.isEmpty() ? "" : " pos=" + discs.get(0).getEntityPos() + " vel=" + discs.get(0).getVelocity()));
			if (i == 2 || i == 5 || i == 8 || i == 12) {
				shot(c, "flight_" + i);
			}
		}
		if (t == 210) {
			float[] hp = {-1};
			var main = c.player.getMainHandStack();
			s.execute(() -> {
				for (var w : s.getWorlds()) {
					for (PigEntity pig : w.getEntitiesByType(EntityType.PIG, p -> true)) {
						hp[0] = pig.getHealth();
					}
				}
			});
			System.out.println("[DISCTEST] RESULT mainHand=" + main + " isDisc=" + main.isOf(ThrowingDiscMod.IRON) + " damage=" + main.getDamage() + "/" + main.getMaxDamage());
			shot(c, "99_after");
		}
		if (t == 215) {
			System.out.println("[DISCTEST] DONE");
			c.scheduleStop();
		}
	}
}
