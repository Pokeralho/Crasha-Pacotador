package com.et;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.*;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;

public class CrashaPacotador implements ModInitializer {
	public static final String MOD_ID = "crashapacotador";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	private static final Random RANDOM = Random.create();
	private static final Set<UUID> TRAPPED_PLAYERS = ConcurrentHashMap.newKeySet();
	private static final Map<UUID, BlockPos> CHAIR_LOCATIONS = new ConcurrentHashMap<>();
	private static final Set<UUID> PRISONERS = ConcurrentHashMap.newKeySet();
	private static final Map<UUID, BlockPos> PRISON_LOCATIONS = new ConcurrentHashMap<>();
	private static final Map<UUID, PlayerData> PLAYER_DATA = new ConcurrentHashMap<>();
	private static final Map<UUID, CheatViolations> CHEAT_VIOLATIONS = new ConcurrentHashMap<>();
	private static final Map<UUID, Integer> TORNADO_PLAYERS = new ConcurrentHashMap<>();
	private static final Map<UUID, List<Long>> packetTimestamps = new ConcurrentHashMap<>();
	private static final Map<UUID, Integer> packetViolations = new ConcurrentHashMap<>();
	private static final AtomicBoolean notificationsEnabled = new AtomicBoolean(true);
	private static final AtomicBoolean ddosDefenseMode = new AtomicBoolean(false);
	private static final AtomicBoolean antiCheatEnabled = new AtomicBoolean(true);
	private static final ConcurrentLinkedQueue<ViolationLogEntry> RECENT_VIOLATIONS = new ConcurrentLinkedQueue<>();
	private static final int MAX_RECENT_VIOLATIONS = 100;
	private static final int MAX_PACKETS_PER_SECOND = 100;
	private static final long PACKET_WINDOW_MS = 1000;
	private static final int VIOLATION_GRACE_PERIODS = 3;
	private static final int PING_THRESHOLD_MS = 300;
	private static final int FLY_AIR_TICKS_THRESHOLD = 100;
	private static final long FLY_VIOLATION_COOLDOWN_MS = 1000;
	private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

	@Override
	public void onInitialize() {
		LOGGER.info("Inicializando CrashaPacotador v1.0.14 (Server-Side)");


		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			if (!environment.dedicated) {
				return;
			}

			dispatcher.register(CommandManager.literal("lagar")
					.requires(source -> source.hasPermissionLevel(4))
					.then(CommandManager.argument("player", EntityArgumentType.player())
							.executes(context -> executeLagCommand(context.getSource(), EntityArgumentType.getPlayer(context, "player")))));

			dispatcher.register(CommandManager.literal("crashar")
					.requires(source -> source.hasPermissionLevel(4))
					.then(CommandManager.argument("player", EntityArgumentType.player())
							.executes(context -> executeCrashCommand(context.getSource(), EntityArgumentType.getPlayer(context, "player")))));

			dispatcher.register(CommandManager.literal("rocket")
					.requires(source -> source.hasPermissionLevel(4))
					.then(CommandManager.argument("player", EntityArgumentType.player())
							.executes(context -> executeRocketCommand(context.getSource(), EntityArgumentType.getPlayer(context, "player")))));

			dispatcher.register(CommandManager.literal("disco")
					.requires(source -> source.hasPermissionLevel(4))
					.then(CommandManager.argument("player", EntityArgumentType.player())
							.executes(context -> executeDiscoCommand(context.getSource(), EntityArgumentType.getPlayer(context, "player")))));

			dispatcher.register(CommandManager.literal("fakeend")
					.requires(source -> source.hasPermissionLevel(4))
					.then(CommandManager.argument("player", EntityArgumentType.player())
							.executes(context -> executeFakeEndCommand(context.getSource(), EntityArgumentType.getPlayer(context, "player")))));

			dispatcher.register(CommandManager.literal("tornado")
					.requires(source -> source.hasPermissionLevel(4))
					.then(CommandManager.argument("player", EntityArgumentType.player())
							.executes(context -> executeTornadoCommand(context.getSource(), EntityArgumentType.getPlayer(context, "player")))));

			dispatcher.register(CommandManager.literal("haunted")
					.requires(source -> source.hasPermissionLevel(4))
					.then(CommandManager.argument("player", EntityArgumentType.player())
							.executes(context -> executeHauntedCommand(context.getSource(), EntityArgumentType.getPlayer(context, "player")))));

			dispatcher.register(CommandManager.literal("slimeflood")
					.requires(source -> source.hasPermissionLevel(4))
					.then(CommandManager.argument("player", EntityArgumentType.player())
							.executes(context -> executeSlimeFloodCommand(context.getSource(), EntityArgumentType.getPlayer(context, "player")))));

			dispatcher.register(CommandManager.literal("herobrine")
					.requires(source -> source.hasPermissionLevel(4))
					.then(CommandManager.argument("player", EntityArgumentType.player())
							.executes(context -> executeHerobrineCommand(context.getSource(), EntityArgumentType.getPlayer(context, "player")))));

			dispatcher.register(CommandManager.literal("skyfall")
					.requires(source -> source.hasPermissionLevel(4))
					.then(CommandManager.argument("player", EntityArgumentType.player())
							.executes(context -> executeSkyfallCommand(context.getSource(), EntityArgumentType.getPlayer(context, "player")))));

			dispatcher.register(CommandManager.literal("cadeira")
					.requires(source -> source.hasPermissionLevel(4))
					.then(CommandManager.argument("player", EntityArgumentType.player())
							.executes(context -> executeCadeiraCommand(context.getSource(), EntityArgumentType.getPlayer(context, "player")))));

			dispatcher.register(CommandManager.literal("liberarcadeira")
					.requires(source -> source.hasPermissionLevel(4))
					.then(CommandManager.argument("player", EntityArgumentType.player())
							.executes(context -> executeLiberarCadeiraCommand(context.getSource(), EntityArgumentType.getPlayer(context, "player")))));

			dispatcher.register(CommandManager.literal("prision")
					.requires(source -> source.hasPermissionLevel(4))
					.then(CommandManager.argument("player", EntityArgumentType.player())
							.executes(context -> executePrisionCommand(context.getSource(), EntityArgumentType.getPlayer(context, "player")))));

			dispatcher.register(CommandManager.literal("freeprision")
					.requires(source -> source.hasPermissionLevel(4))
					.then(CommandManager.argument("player", EntityArgumentType.player())
							.executes(context -> executeFreePrisionCommand(context.getSource(), EntityArgumentType.getPlayer(context, "player")))));

			dispatcher.register(CommandManager.literal("glitch")
					.requires(source -> source.hasPermissionLevel(4))
					.then(CommandManager.argument("player", EntityArgumentType.player())
							.executes(context -> executeGlitchCommand(context.getSource(), EntityArgumentType.getPlayer(context, "player")))));

			dispatcher.register(CommandManager.literal("seen")
					.requires(source -> source.hasPermissionLevel(4))
					.then(CommandManager.argument("player", EntityArgumentType.player())
							.executes(context -> executeSeenCommand(context.getSource(), EntityArgumentType.getPlayer(context, "player")))));

			dispatcher.register(CommandManager.literal("anticheat")
					.requires(source -> source.hasPermissionLevel(4))
					.then(CommandManager.literal("enable")
							.executes(context -> {
								antiCheatEnabled.set(true);
								context.getSource().sendFeedback(() -> Text.literal("Anti-cheat system enabled"), true);
								return 1;
							}))
					.then(CommandManager.literal("disable")
							.executes(context -> {
								antiCheatEnabled.set(false);
								CHEAT_VIOLATIONS.clear();
								RECENT_VIOLATIONS.clear();
								context.getSource().sendFeedback(() -> Text.literal("Anti-cheat system disabled"), true);
								return 1;
							}))
					.then(CommandManager.literal("notifications")
							.requires(source -> source.hasPermissionLevel(4))
							.then(CommandManager.literal("enable")
									.executes(context -> {
										notificationsEnabled.set(true);
										context.getSource().sendFeedback(() -> Text.literal("Anti-cheat notifications enabled"), true);
										return 1;
									}))
							.then(CommandManager.literal("disable")
									.executes(context -> {
										notificationsEnabled.set(false);
										context.getSource().sendFeedback(() -> Text.literal("Anti-cheat notifications disabled"), true);
										return 1;
									})))
					.then(CommandManager.literal("ddosdefense")
							.requires(source -> source.hasPermissionLevel(4))
							.then(CommandManager.literal("enable")
									.executes(context -> {
										ddosDefenseMode.set(true);
										context.getSource().sendFeedback(() -> Text.literal("DDoS defense mode enabled"), true);
										return 1;
									}))
							.then(CommandManager.literal("disable")
									.executes(context -> {
										ddosDefenseMode.set(false);
										context.getSource().sendFeedback(() -> Text.literal("DDoS defense mode disabled"), true);
										return 1;
									})))
					.then(CommandManager.literal("status")
							.requires(source -> source.hasPermissionLevel(4))
							.executes(context -> {
								context.getSource().sendFeedback(() -> Text.literal(
										"Anti-Cheat Status:\n" +
												"Anti-Cheat: " + (antiCheatEnabled.get() ? "Enabled" : "Disabled") + "\n" +
												"Notifications: " + (notificationsEnabled.get() ? "Enabled" : "Disabled") + "\n" +
												"DDoS Defense: " + (ddosDefenseMode.get() ? "Enabled" : "Disabled")
								), false);
								return 1;
							}))
					.then(CommandManager.literal("log")
							.requires(source -> source.hasPermissionLevel(4))
							.executes(context -> {
								StringBuilder logMessage = new StringBuilder("Recent Anti-Cheat Violations (Last " + MAX_RECENT_VIOLATIONS + "):\n");
								if (RECENT_VIOLATIONS.isEmpty()) {
									logMessage.append("No violations recorded.\n");
								} else {
									for (ViolationLogEntry entry : RECENT_VIOLATIONS) {
										logMessage.append(String.format("[%s] %s (%s) - %s\n",
												entry.timestamp.format(DATE_TIME_FORMATTER),
												entry.playerName,
												entry.playerUUID,
												entry.violationType));
									}
								}
								context.getSource().sendFeedback(() -> Text.literal(logMessage.toString()), false);
								return 1;
							})));
		});


		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayerEntity player = handler.getPlayer();
			UUID uuid = player.getUuid();
			PlayerData data = new PlayerData();
			data.clientBrand = "unknown";
			data.mods = new ArrayList<>();
			PLAYER_DATA.put(uuid, data);
			packetTimestamps.put(uuid, new ArrayList<>());
			packetViolations.put(uuid, 0);


			if (ddosDefenseMode.get()) {
				String username = player.getName().getString();
				if (!username.matches("^[a-zA-Z0-9_]{3,16}$")) {
					player.networkHandler.disconnect(Text.literal("Invalid username detected (possible bot)"));
					LOGGER.warn("Blocked potential bot: {} (UUID: {})", username, uuid);
				}
			}
		});


		PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
			if (antiCheatEnabled.get() && player instanceof ServerPlayerEntity serverPlayer) {
				if (serverPlayer.networkHandler.getLatency() > PING_THRESHOLD_MS) {
					return true;
				}
				CheatViolations violations = CHEAT_VIOLATIONS.computeIfAbsent(player.getUuid(), k -> new CheatViolations());
				violations.blockBreaks++;
				if (violations.blockBreaks > 15) {
					logCheat(serverPlayer, "Nuker detected (too many block breaks)");
					return false;
				}
			}
			return true;
		});


		UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
			if (antiCheatEnabled.get() && player instanceof ServerPlayerEntity serverPlayer) {
				if (serverPlayer.networkHandler.getLatency() > PING_THRESHOLD_MS) {
					return ActionResult.PASS;
				}
				BlockPos pos = hitResult.getBlockPos();
				double distance = serverPlayer.getPos().distanceTo(new Vec3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5));
				if (distance > 6.0) {
					logCheat(serverPlayer, "Reach hack detected (distance: " + distance + ")");
				}
			}
			return ActionResult.PASS;
		});


		ServerTickEvents.END_SERVER_TICK.register(server -> {

			List<ServerPlayerEntity> players = new ArrayList<>(server.getPlayerManager().getPlayerList());
			for (ServerPlayerEntity player : players) {
				UUID uuid = player.getUuid();


				if (TRAPPED_PLAYERS.contains(uuid)) {
					BlockPos chairPos = CHAIR_LOCATIONS.get(uuid);
					if (chairPos != null && !player.getBlockPos().equals(chairPos)) {
						player.teleport((ServerWorld) player.getWorld(), chairPos.getX() + 0.5, chairPos.getY(), chairPos.getZ() + 0.5, Set.of(), player.getYaw(), player.getPitch(), false);
						player.sendMessage(Text.literal("Você está preso na cadeira!"), true);
					}
				}


				if (PRISONERS.contains(uuid)) {
					BlockPos prisonPos = PRISON_LOCATIONS.get(uuid);
					if (prisonPos != null && !player.getBlockPos().equals(prisonPos)) {
						player.teleport((ServerWorld) player.getWorld(), prisonPos.getX() + 0.5, prisonPos.getY(), prisonPos.getZ() + 0.5, Set.of(), player.getYaw(), player.getPitch(), false);
						player.sendMessage(Text.literal("Você está preso na prisão eterna!"), true);
					}
				}


				if (TORNADO_PLAYERS.containsKey(uuid)) {
					int ticks = TORNADO_PLAYERS.get(uuid);
					if (ticks > 0) {
						player.setVelocity((RANDOM.nextDouble() - 0.5) * 2, 1.0, (RANDOM.nextDouble() - 0.5) * 2);
						TORNADO_PLAYERS.put(uuid, ticks - 1);
					} else {
						TORNADO_PLAYERS.remove(uuid);
					}
				}


				CheatViolations violations = CHEAT_VIOLATIONS.computeIfAbsent(uuid, k -> new CheatViolations());
				if (antiCheatEnabled.get() && player.networkHandler.getLatency() <= PING_THRESHOLD_MS) {

					checkFlyHack(player, violations);


					if (player.isTouchingWater() && player.getVelocity().y == 0 && player.getVelocity().horizontalLength() > 0.1) {
						violations.waterWalkTicks++;
						if (violations.waterWalkTicks > 10) {
							logCheat(player, "Water walking hack detected");
						}
					} else {
						violations.waterWalkTicks = 0;
					}
				} else {
					violations.airTicks = 0;
					violations.waterWalkTicks = 0;
					violations.isFalling = false;
					violations.fallTicks = 0;
				}

				if (violations.lastTick != server.getTicks()) {
					violations.blockBreaks = 0;
					violations.lastTick = server.getTicks();
				}


				if (ddosDefenseMode.get() && antiCheatEnabled.get() && player.networkHandler.getLatency() <= PING_THRESHOLD_MS) {
					long currentTime = System.currentTimeMillis();
					List<Long> timestamps = packetTimestamps.computeIfAbsent(uuid, k -> new ArrayList<>());
					synchronized (timestamps) {
						timestamps.add(currentTime);
						timestamps.removeIf(ts -> currentTime - ts > PACKET_WINDOW_MS);
						if (timestamps.size() > MAX_PACKETS_PER_SECOND) {
							int violationCount = packetViolations.getOrDefault(uuid, 0) + 1;
							packetViolations.put(uuid, violationCount);
							if (violationCount >= VIOLATION_GRACE_PERIODS) {
								player.networkHandler.disconnect(Text.literal("Kicked for packet spam (DDoS defense)"));
								if (notificationsEnabled.get()) {
									notifyOperators(player, "Packet spam detected (DDoS defense)");
								}
								LOGGER.warn("Kicked {} for packet spam (DDoS defense)", player.getName().getString());
								packetViolations.put(uuid, 0);
							}
						} else {
							packetViolations.put(uuid, 0);
						}
					}
				}
			}
		});
	}

	private static void checkFlyHack(ServerPlayerEntity player, CheatViolations violations) {
		UUID uuid = player.getUuid();

		if (player.isCreative()) {
			LOGGER.debug("Fly check skipped for {}: In Creative mode", player.getName().getString());
			violations.airTicks = 0;
			violations.isFalling = false;
			violations.fallTicks = 0;
			return;
		}
		if (player.isSpectator()) {
			LOGGER.debug("Fly check skipped for {}: In Spectator mode", player.getName().getString());
			violations.airTicks = 0;
			violations.isFalling = false;
			violations.fallTicks = 0;
			return;
		}

		if (TORNADO_PLAYERS.containsKey(uuid)) {
			LOGGER.debug("Fly check skipped for {}: In TORNADO_PLAYERS", player.getName().getString());
			violations.airTicks = 0;
			violations.isFalling = false;
			violations.fallTicks = 0;
			return;
		}
		if (player.hasStatusEffect(StatusEffects.LEVITATION)) {
			LOGGER.debug("Fly check skipped for {}: Has LEVITATION effect", player.getName().getString());
			violations.airTicks = 0;
			violations.isFalling = false;
			violations.fallTicks = 0;
			return;
		}
		if (player.getVelocity().y > 0.3) {
			LOGGER.debug("Fly check skipped for {}: High vertical velocity ({})", player.getName().getString(), player.getVelocity().y);
			violations.airTicks = 0;
			violations.isFalling = false;
			violations.fallTicks = 0;
			return;
		}
		if (player.getEquippedStack(EquipmentSlot.CHEST).getItem().equals(Items.ELYTRA)) {
			LOGGER.debug("Fly check skipped for {}: Wearing elytra", player.getName().getString());
			violations.airTicks = 0;
			violations.isFalling = false;
			violations.fallTicks = 0;
			return;
		}


		double currentY = player.getY();
		if (!player.isOnGround() && !player.isTouchingWater() && !player.isInLava() && !player.isClimbing()) {
			if (!violations.isFalling && player.getVelocity().y < -0.1) {

				violations.isFalling = true;
				violations.fallStartY = currentY;
				violations.fallTicks = 0;
				LOGGER.debug("Fall started for {} at Y={}", player.getName().getString(), currentY);
			}

			if (violations.isFalling) {
				violations.fallTicks++;
				double fallDistance = violations.fallStartY - currentY;


				if (fallDistance > 5 && violations.fallTicks < 100) {
					LOGGER.debug("Fly check skipped for {}: Player is falling (Y={}, distance={}, ticks={})",
							player.getName().getString(), currentY, fallDistance, violations.fallTicks);
					violations.airTicks = 0;
					violations.lastY = currentY;
					return;
				} else if (violations.fallTicks >= 100 || fallDistance <= 5) {

					violations.isFalling = false;
					violations.fallTicks = 0;
					LOGGER.debug("Fall ended for {}: Insufficient distance ({}) or too long (ticks={})",
							player.getName().getString(), fallDistance, violations.fallTicks);
				}
			}

			violations.airTicks++;
			if (violations.airTicks > FLY_AIR_TICKS_THRESHOLD) {
				logCheat(player, "Fly hack detected");
			}
		} else {
			violations.airTicks = 0;
			violations.isFalling = false;
			violations.fallTicks = 0;
		}
		violations.lastY = currentY;
	}

	private static void broadcastMessage(ServerPlayerEntity target, String punishment) {
		if (target.getServer() != null) {
			target.getServer().sendMessage(Text.literal(
					"Player " + target.getName().getString() + " is suffering " + punishment + " for doing wrong things!"
			));
		}
	}

	private static void notifyOperators(ServerPlayerEntity player, String reason) {
		if (player.getServer() == null || !notificationsEnabled.get()) return;
		String message = player.getName().getString() + " (UUID: " + player.getUuid() + ") suspected of: " + reason;
		for (ServerPlayerEntity op : player.getServer().getPlayerManager().getPlayerList()) {
			if (op.hasPermissionLevel(4)) {
				op.sendMessage(Text.literal(message), false);
			}
		}
		LOGGER.warn(message);
	}

	private static void logCheat(ServerPlayerEntity player, String reason) {
		UUID uuid = player.getUuid();
		CheatViolations violations = CHEAT_VIOLATIONS.computeIfAbsent(uuid, k -> new CheatViolations());


		long currentTime = System.currentTimeMillis();
		if (reason.equals("Fly hack detected") && (currentTime - violations.lastFlyViolationTime) < FLY_VIOLATION_COOLDOWN_MS) {
			LOGGER.debug("Fly violation skipped for {}: Within cooldown", player.getName().getString());
			return;
		}


		if (violations.pendingDisconnect || !player.getServer().getPlayerManager().getPlayerList().contains(player)) {
			LOGGER.debug("Cheat log skipped for {}: Already disconnecting or disconnected", player.getName().getString());
			return;
		}


		ViolationLogEntry entry = new ViolationLogEntry(
				player.getName().getString(),
				uuid.toString(),
				reason,
				LocalDateTime.now()
		);
		violations.violationHistory.add(entry);
		RECENT_VIOLATIONS.add(entry);
		while (RECENT_VIOLATIONS.size() > MAX_RECENT_VIOLATIONS) {
			RECENT_VIOLATIONS.poll();
		}

		violations.count++;
		violations.lastViolationTime = currentTime;
		if (reason.equals("Fly hack detected")) {
			violations.lastFlyViolationTime = currentTime;
		}
		notifyOperators(player, reason);
		if (violations.count >= 3 && (System.currentTimeMillis() - violations.firstViolationTime) < 300000) {
			violations.pendingDisconnect = true;
			player.networkHandler.disconnect(Text.literal("Kicked for suspected cheating: " + reason));
			LOGGER.warn("Kicked {} for repeated cheating violations", player.getName().getString());

			CHEAT_VIOLATIONS.remove(uuid);
		}
		if (violations.count == 1) {
			violations.firstViolationTime = System.currentTimeMillis();
		}
	}

	private static int executeLagCommand(ServerCommandSource source, ServerPlayerEntity target) {
		try {
			Vec3d pos = target.getPos();
			broadcastMessage(target, "insane lag");

			for (int i = 0; i < 15000; i++) {
				target.networkHandler.sendPacket(new EntitySpawnS2CPacket(
						target.getId() + 1000 + i,
						UUID.randomUUID(),
						pos.x + (RANDOM.nextDouble() * 40 - 20),
						pos.y + (RANDOM.nextDouble() * 40),
						pos.z + (RANDOM.nextDouble() * 40 - 20),
						(float)(RANDOM.nextDouble() * 360.0 - 180.0),
						(float)(RANDOM.nextDouble() * 360.0 - 180.0),
						EntityType.ARMOR_STAND,
						0,
						new Vec3d(RANDOM.nextDouble() * 15 - 7.5, RANDOM.nextDouble() * 15, RANDOM.nextDouble() * 15 - 7.5),
						0.0
				));
			}

			for (int i = 0; i < 30000; i++) {
				target.networkHandler.sendPacket(new ParticleS2CPacket(
						ParticleTypes.SMOKE,
						true,
						false,
						pos.x + (RANDOM.nextDouble() * 30 - 15),
						pos.y + (RANDOM.nextDouble() * 30),
						pos.z + (RANDOM.nextDouble() * 30 - 15),
						3.0f,
						3.0f,
						3.0f,
						4.0f,
						300
				));
			}

			for (int i = 0; i < 100; i++) {
				target.getWorld().playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.PLAYERS, 1.0f, 1.0f);
				target.getWorld().playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 1.0f, 1.0f);
				target.getWorld().playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENTITY_GHAST_SCREAM, SoundCategory.PLAYERS, 1.0f, (float)(RANDOM.nextDouble() * 2));
			}

			for (int i = -10; i <= 10; i++) {
				for (int j = -10; j <= 10; j++) {
					for (int k = -10; k <= 10; k++) {
						BlockPos fakePos = new BlockPos((int)pos.x + i, (int)pos.y + j, (int)pos.z + k);
						target.networkHandler.sendPacket(new BlockUpdateS2CPacket(
								fakePos,
								RANDOM.nextBoolean() ? Blocks.OBSIDIAN.getDefaultState() : Blocks.AIR.getDefaultState()
						));
					}
				}
			}

			for (int i = -2; i <= 2; i++) {
				for (int j = -2; j <= 2; j++) {
					target.networkHandler.sendPacket(new UnloadChunkS2CPacket(
							new ChunkPos((int)(pos.x / 16) + i, (int)(pos.z / 16) + j)
					));
				}
			}

			for (int i = 0; i < 10; i++) {
				target.teleport((ServerWorld) target.getWorld(),
						pos.x + (RANDOM.nextDouble() * 5 - 2.5),
						pos.y,
						pos.z + (RANDOM.nextDouble() * 5 - 2.5),
						Set.of(),
						target.getYaw(),
						target.getPitch(),
						false
				);
			}

			target.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 180 * 20, 255, false, true, true));
			target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 180 * 20, 255, false, true, true));
			target.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 180 * 20, 255, false, true, true));
			target.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 180 * 20, 15, false, true, true));

			source.sendMessage(Text.literal("O client de " + target.getName().getString() + " foi completamente lagado!"));
			return 1;
		} catch (Exception e) {
			source.sendError(Text.literal("Erro: " + e.getMessage()));
			return 0;
		}
	}

	private static int executeCrashCommand(ServerCommandSource source, ServerPlayerEntity target) {
		try {
			Vec3d pos = target.getPos();
			broadcastMessage(target, "a complete client crash");

			for (int i = 0; i < 50000; i++) {
				target.networkHandler.sendPacket(new EntitySpawnS2CPacket(
						target.getId() + 1000 + i,
						UUID.randomUUID(),
						pos.x + (RANDOM.nextDouble() * 1e8 - 5e7),
						pos.y + (RANDOM.nextDouble() * 1e8),
						pos.z + (RANDOM.nextDouble() * 1e8 - 5e7),
						(float)(RANDOM.nextDouble() * 360.0 - 180.0),
						(float)(RANDOM.nextDouble() * 360.0 - 180.0),
						EntityType.ARMOR_STAND,
						Integer.MAX_VALUE,
						new Vec3d(RANDOM.nextDouble() * 1e6, RANDOM.nextDouble() * 1e6, RANDOM.nextDouble() * 1e6),
						RANDOM.nextDouble() * 360.0
				));
			}

			for (int i = 0; i < 100000; i++) {
				target.networkHandler.sendPacket(new ParticleS2CPacket(
						ParticleTypes.EXPLOSION_EMITTER,
						true,
						false,
						pos.x + (RANDOM.nextDouble() * 100 - 50),
						pos.y + (RANDOM.nextDouble() * 100),
						pos.z + (RANDOM.nextDouble() * 100 - 50),
						10.0f,
						10.0f,
						10.0f,
						20.0f,
						1000
				));
			}

			for (int i = 0; i < 10000; i++) {
				target.networkHandler.sendPacket(new ParticleS2CPacket(
						ParticleTypes.SMOKE,
						true,
						false,
						pos.x + (RANDOM.nextDouble() * 1e6 - 5e5),
						pos.y + (RANDOM.nextDouble() * 1e6),
						pos.z + (RANDOM.nextDouble() * 1e6 - 5e5),
						Float.MAX_VALUE,
						Float.MAX_VALUE,
						Float.MAX_VALUE,
						Float.MAX_VALUE,
						Integer.MAX_VALUE
				));
			}

			target.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, Integer.MAX_VALUE, 255, false, true, true));
			target.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, Integer.MAX_VALUE, 255, false, true, true));
			target.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, Integer.MAX_VALUE, 255, false, true, true));
			target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, Integer.MAX_VALUE, 255, false, true, true));

			target.getServer().getCommandManager().executeWithPrefix(
					target.getServer().getCommandSource(),
					"kick " + target.getName().getString() + " Seu client travou devido a atividades suspeitas!"
			);

			source.sendMessage(Text.literal("Tentativa de travar completamente o client de " + target.getName().getString()));
			return 1;
		} catch (Exception e) {
			source.sendError(Text.literal("Erro: " + e.getMessage()));
			target.networkHandler.disconnect(Text.literal("Erro critico detectado no seu client."));
			return 0;
		}
	}

	private static int executeRocketCommand(ServerCommandSource source, ServerPlayerEntity target) {
		try {
			Vec3d pos = target.getPos();
			broadcastMessage(target, "a rocket launch");

			for (int i = 0; i < 100; i++) {
				target.networkHandler.sendPacket(new ParticleS2CPacket(
						ParticleTypes.FIREWORK,
						true,
						false,
						pos.x,
						pos.y + i * 0.5,
						pos.z,
						0.5f,
						1.0f,
						0.5f,
						1.0f,
						50
				));
				target.getWorld().playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, SoundCategory.PLAYERS, 1.0f, 1.0f);
			}

			target.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 5 * 20, 50, false, true, true));
			target.setVelocity(0, 10, 0);

			target.getServer().getCommandManager().executeWithPrefix(
					target.getCommandSource(),
					"execute at " + target.getName().getString() + " run particle minecraft:explosion_emitter ~ ~10 ~ 1 1 1 1 10"
			);

			source.sendMessage(Text.literal("Lançou " + target.getName().getString() + " aos céus com um foguete!"));
			return 1;
		} catch (Exception e) {
			source.sendError(Text.literal("Erro: " + e.getMessage()));
			return 0;
		}
	}

	private static int executeDiscoCommand(ServerCommandSource source, ServerPlayerEntity target) {
		try {
			Vec3d pos = target.getPos();
			broadcastMessage(target, "a disco party");

			for (int i = 0; i < 500; i++) {
				target.networkHandler.sendPacket(new ParticleS2CPacket(
						ParticleTypes.NOTE,
						true,
						false,
						pos.x + (RANDOM.nextDouble() * 4 - 2),
						pos.y + (RANDOM.nextDouble() * 4),
						pos.z + (RANDOM.nextDouble() * 4 - 2),
						(float)(RANDOM.nextDouble()),
						0.5f,
						0.5f,
						1.0f,
						50
				));
				target.getWorld().playSound(null, pos.x, pos.y, pos.z, SoundEvents.BLOCK_NOTE_BLOCK_HARP, SoundCategory.PLAYERS, 1.0f, (float)(RANDOM.nextDouble() * 2));
			}

			target.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 10 * 20, 10, false, true, true));

			source.sendMessage(Text.literal("Transformou o mundo de " + target.getName().getString() + " em uma discoteca!"));
			return 1;
		} catch (Exception e) {
			source.sendError(Text.literal("Erro: " + e.getMessage()));
			return 0;
		}
	}

	private static int executeFakeEndCommand(ServerCommandSource source, ServerPlayerEntity target) {
		try {
			Vec3d pos = target.getPos();
			broadcastMessage(target, "a fake End dimension");

			for (int i = 0; i < 1000; i++) {
				target.networkHandler.sendPacket(new ParticleS2CPacket(
						ParticleTypes.DRAGON_BREATH,
						true,
						false,
						pos.x + (RANDOM.nextDouble() * 20 - 10),
						pos.y + (RANDOM.nextDouble() * 20),
						pos.z + (RANDOM.nextDouble() * 20 - 10),
						1.0f,
						1.0f,
						1.0f,
						2.0f,
						100
				));
				target.getWorld().playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.PLAYERS, 1.0f, 1.0f);
			}

			target.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 20 * 20, 10, false, true, true));
			target.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 20 * 20, 10, false, true, true));

			source.sendMessage(Text.literal("Enviou " + target.getName().getString() + " para uma falsa dimensão do End!"));
			return 1;
		} catch (Exception e) {
			source.sendError(Text.literal("Erro: " + e.getMessage()));
			return 0;
		}
	}

	private static int executeTornadoCommand(ServerCommandSource source, ServerPlayerEntity target) {
		try {
			Vec3d pos = target.getPos();
			broadcastMessage(target, "a chaotic tornado to oblivion");


			for (int i = 0; i < 2000; i++) {
				target.networkHandler.sendPacket(new ParticleS2CPacket(
						ParticleTypes.SMOKE,
						true,
						false,
						pos.x + (RANDOM.nextDouble() * 15 - 7.5),
						pos.y + (RANDOM.nextDouble() * 30),
						pos.z + (RANDOM.nextDouble() * 15 - 7.5),
						2.0f,
						3.0f,
						2.0f,
						5.0f,
						200
				));
				target.networkHandler.sendPacket(new ParticleS2CPacket(
						ParticleTypes.CLOUD,
						true,
						false,
						pos.x + (RANDOM.nextDouble() * 15 - 7.5),
						pos.y + (RANDOM.nextDouble() * 30),
						pos.z + (RANDOM.nextDouble() * 15 - 7.5),
						1.0f,
						2.0f,
						1.0f,
						3.0f,
						100
				));
			}


			for (int i = 0; i < 20; i++) {
				target.getWorld().playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENTITY_WIND_CHARGE_WIND_BURST, SoundCategory.PLAYERS, 2.0f, 1.0f);
				target.getWorld().playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.PLAYERS, 2.0f, 1.0f);
			}


			target.setVelocity((RANDOM.nextDouble() - 0.5) * 10, 50.0, (RANDOM.nextDouble() - 0.5) * 10);
			target.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 30 * 20, 20, false, true, true));
			target.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 30 * 20, 10, false, true, true));
			target.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 10 * 20, 50, false, true, true));


			TORNADO_PLAYERS.put(target.getUuid(), 200);

			source.sendMessage(Text.literal("Lançou " + target.getName().getString() + " ao caos de um tornado épico!"));
			return 1;
		} catch (Exception e) {
			source.sendError(Text.literal("Erro: " + e.getMessage()));
			return 0;
		}
	}

	private static int executeHauntedCommand(ServerCommandSource source, ServerPlayerEntity target) {
		try {
			Vec3d pos = target.getPos();
			broadcastMessage(target, "a haunted experience");

			for (int i = 0; i < 1000; i++) {
				target.networkHandler.sendPacket(new ParticleS2CPacket(
						ParticleTypes.SOUL,
						true,
						false,
						pos.x + (RANDOM.nextDouble() * 8 - 4),
						pos.y + (RANDOM.nextDouble() * 8),
						pos.z + (RANDOM.nextDouble() * 8 - 4),
						0.5f,
						0.5f,
						0.5f,
						1.0f,
						50
				));
				target.getWorld().playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.PLAYERS, 1.0f, 1.0f);
			}

			target.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 15 * 20, 20, false, true, true));
			target.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 15 * 20, 10, false, true, true));

			source.sendMessage(Text.literal("Assombrou " + target.getName().getString() + " com espíritos!"));
			return 1;
		} catch (Exception e) {
			source.sendError(Text.literal("Erro: " + e.getMessage()));
			return 0;
		}
	}

	private static int executeSlimeFloodCommand(ServerCommandSource source, ServerPlayerEntity target) {
		try {
			Vec3d pos = target.getPos();
			broadcastMessage(target, "a slime flood");

			for (int i = 0; i < 1000; i++) {
				target.networkHandler.sendPacket(new ParticleS2CPacket(
						ParticleTypes.ITEM_SLIME,
						true,
						false,
						pos.x + (RANDOM.nextDouble() * 10 - 5),
						pos.y + (RANDOM.nextDouble() * 5),
						pos.z + (RANDOM.nextDouble() * 10 - 5),
						1.0f,
						0.5f,
						1.0f,
						2.0f,
						100
				));
				target.getWorld().playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENTITY_SLIME_SQUISH, SoundCategory.PLAYERS, 1.0f, 1.0f);
			}

			target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 15 * 20, 10, false, true, true));
			target.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 15 * 20, 10, false, true, true));

			source.sendMessage(Text.literal("Inundou " + target.getName().getString() + " com slime!"));
			return 1;
		} catch (Exception e) {
			source.sendError(Text.literal("Erro: " + e.getMessage()));
			return 0;
		}
	}

	private static int executeHerobrineCommand(ServerCommandSource source, ServerPlayerEntity target) {
		try {
			Vec3d pos = target.getPos();
			broadcastMessage(target, "a Herobrine haunting");

			for (int i = 0; i < 10; i++) {
				target.networkHandler.sendPacket(new EntitySpawnS2CPacket(
						target.getId() + 1000 + i,
						UUID.randomUUID(),
						pos.x + (RANDOM.nextDouble() * 20 - 10),
						pos.y,
						pos.z + (RANDOM.nextDouble() * 20 - 10),
						(float)(RANDOM.nextDouble() * 360.0 - 180.0),
						(float)(RANDOM.nextDouble() * 360.0 - 180.0),
						EntityType.ZOMBIE,
						0,
						new Vec3d(0, 0, 0),
						0.0
				));
			}

			for (int i = 0; i < 20; i++) {
				target.getWorld().playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENTITY_GHAST_SCREAM, SoundCategory.PLAYERS, 1.0f, (float)(RANDOM.nextDouble() * 2));
				target.getWorld().playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMBIENT_CAVE, SoundCategory.PLAYERS, 1.0f, 1.0f);
			}

			target.getServer().getCommandManager().executeWithPrefix(
					target.getCommandSource(),
					"setblock ~ ~ ~ minecraft:oak_sign{block_entity_data:{front_text:{messages:['{\"text\":\"Herobrine está aqui...\"}','\"\"','\"\"','\"\"']}}}"
			);

			for (int i = 0; i < 5; i++) {
				target.teleport((ServerWorld) target.getWorld(),
						pos.x + (RANDOM.nextDouble() * 10 - 5),
						pos.y,
						pos.z + (RANDOM.nextDouble() * 10 - 5),
						Set.of(),
						target.getYaw(),
						target.getPitch(),
						false
				);
			}

			target.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 20 * 20, 10, false, true, true));
			target.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 20 * 20, 10, false, true, true));

			source.sendMessage(Text.literal("Invocou Herobrine para assombrar " + target.getName().getString() + "!"));
			return 1;
		} catch (Exception e) {
			source.sendError(Text.literal("Erro: " + e.getMessage()));
			return 0;
		}
	}

	private static int executeSkyfallCommand(ServerCommandSource source, ServerPlayerEntity target) {
		try {
			Vec3d pos = target.getPos();
			ServerWorld world = (ServerWorld) target.getWorld();
			broadcastMessage(target, "a skyfall of chaos");

			int tntCount = 0;
			for (int i = 0; i < 50; i++) {
				EntityType<?> type = switch (RANDOM.nextInt(3)) {
					case 0 -> EntityType.FALLING_BLOCK;
					case 1 -> EntityType.TNT;
					default -> EntityType.FALLING_BLOCK;
				};

				double x = pos.x + (RANDOM.nextDouble() * 10 - 5);
				double y = pos.y + 20 + (RANDOM.nextDouble() * 10);
				double z = pos.z + (RANDOM.nextDouble() * 10 - 5);

				if (type == EntityType.TNT && tntCount < 10) {
					TntEntity tnt = new TntEntity(world, x, y, z, null);
					tnt.setFuse(80);
					world.spawnEntity(tnt);
					tntCount++;
				} else if (type == EntityType.FALLING_BLOCK) {
					int data = RANDOM.nextBoolean() ? Block.getRawIdFromState(Blocks.ANVIL.getDefaultState()) : Block.getRawIdFromState(Blocks.SAND.getDefaultState());
					target.networkHandler.sendPacket(new EntitySpawnS2CPacket(
							target.getId() + 1000 + i,
							UUID.randomUUID(),
							x,
							y,
							z,
							0.0f,
							0.0f,
							EntityType.FALLING_BLOCK,
							data,
							new Vec3d(0, -5, 0),
							0.0
					));
				}

				world.playSound(null, x, y, z, SoundEvents.ENTITY_TNT_PRIMED, SoundCategory.PLAYERS, 1.0f, 1.0f);
			}

			target.setVelocity(0, 1, 0);
			target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 10 * 20, 5, false, true, true));
			target.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 10 * 20, 2, false, true, true));

			source.sendMessage(Text.literal("Fez o céu desabar sobre " + target.getName().getString() + " com explosões!"));
			return 1;
		} catch (Exception e) {
			source.sendError(Text.literal("Erro: " + e.getMessage()));
			return 0;
		}
	}

	private static int executeCadeiraCommand(ServerCommandSource source, ServerPlayerEntity target) {
		try {
			Vec3d pos = target.getPos();
			BlockPos chairPos = new BlockPos((int)pos.x, (int)pos.y, (int)pos.z);
			broadcastMessage(target, "imprisonment in a chair");

			target.getWorld().setBlockState(chairPos, Blocks.BEDROCK.getDefaultState());
			target.getWorld().setBlockState(chairPos.up(), Blocks.BEDROCK.getDefaultState());
			target.getWorld().setBlockState(chairPos.north(), Blocks.BEDROCK.getDefaultState());
			target.getWorld().setBlockState(chairPos.south(), Blocks.BEDROCK.getDefaultState());
			target.getWorld().setBlockState(chairPos.east(), Blocks.BEDROCK.getDefaultState());
			target.getWorld().setBlockState(chairPos.west(), Blocks.BEDROCK.getDefaultState());

			TRAPPED_PLAYERS.add(target.getUuid());
			CHAIR_LOCATIONS.put(target.getUuid(), chairPos);

			target.teleport((ServerWorld) target.getWorld(), pos.x + 0.5, pos.y, pos.z + 0.5, Set.of(), target.getYaw(), target.getPitch(), false);
			target.sendMessage(Text.literal("Você一緒 preso na cadeira! Só um operador pode te libertar!"), true);

			target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, Integer.MAX_VALUE, 10, false, true, true));
			target.getServer().getCommandManager().executeWithPrefix(
					target.getServer().getCommandSource(),
					"gamemode adventure " + target.getName().getString()
			);

			source.sendMessage(Text.literal("Prendeu " + target.getName().getString() + " na cadeira!"));
			return 1;
		} catch (Exception e) {
			source.sendError(Text.literal("Erro: " + e.getMessage()));
			return 0;
		}
	}

	private static int executeLiberarCadeiraCommand(ServerCommandSource source, ServerPlayerEntity target) {
		try {
			if (TRAPPED_PLAYERS.contains(target.getUuid())) {
				BlockPos chairPos = CHAIR_LOCATIONS.get(target.getUuid());
				broadcastMessage(target, "release from the chair");

				target.getWorld().setBlockState(chairPos, Blocks.AIR.getDefaultState());
				target.getWorld().setBlockState(chairPos.up(), Blocks.AIR.getDefaultState());
				target.getWorld().setBlockState(chairPos.north(), Blocks.AIR.getDefaultState());
				target.getWorld().setBlockState(chairPos.south(), Blocks.AIR.getDefaultState());
				target.getWorld().setBlockState(chairPos.east(), Blocks.AIR.getDefaultState());
				target.getWorld().setBlockState(chairPos.west(), Blocks.AIR.getDefaultState());

				TRAPPED_PLAYERS.remove(target.getUuid());
				CHAIR_LOCATIONS.remove(target.getUuid());
				target.clearStatusEffects();
				target.getServer().getCommandManager().executeWithPrefix(
						target.getServer().getCommandSource(),
						"gamemode survival " + target.getName().getString()
				);
				target.sendMessage(Text.literal("Você foi libertado da cadeira!"), true);

				source.sendMessage(Text.literal("Libertou " + target.getName().getString() + " da cadeira!"));
				return 1;
			} else {
				source.sendError(Text.literal("O jogador " + target.getName().getString() + " não está preso!"));
				return 0;
			}
		} catch (Exception e) {
			source.sendError(Text.literal("Erro: " + e.getMessage()));
			return 0;
		}
	}

	private static int executePrisionCommand(ServerCommandSource source, ServerPlayerEntity target) {
		try {
			Vec3d pos = target.getPos();
			BlockPos prisonPos = new BlockPos((int)pos.x, (int)pos.y, (int)pos.z);
			broadcastMessage(target, "eternal imprisonment");


			for (int x = -1; x <= 1; x++) {
				for (int y = -1; y <= 1; y++) {
					for (int z = -1; z <= 1; z++) {
						if (x == 0 && y == 0 && z == 0) continue;
						target.getWorld().setBlockState(prisonPos.add(x, y, z), Blocks.BEDROCK.getDefaultState());
					}
				}
			}


			for (int i = 0; i < 200; i++) {
				target.networkHandler.sendPacket(new ParticleS2CPacket(
						ParticleTypes.ASH,
						true,
						false,
						pos.x + (RANDOM.nextDouble() * 3 - 1.5),
						pos.y + (RANDOM.nextDouble() * 3),
						pos.z + (RANDOM.nextDouble() * 3 - 1.5),
						0.5f,
						0.5f,
						0.5f,
						1.0f,
						50
				));
			}
			target.getWorld().playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.PLAYERS, 1.0f, 1.0f);

			PRISONERS.add(target.getUuid());
			PRISON_LOCATIONS.put(target.getUuid(), prisonPos);

			target.teleport((ServerWorld) target.getWorld(), prisonPos.getX() + 0.5, prisonPos.getY(), prisonPos.getZ() + 0.5, Set.of(), target.getYaw(), target.getPitch(), false);
			target.sendMessage(Text.literal("Você foi preso na prisão eterna! Só um operador pode te libertar!"), true);

			target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, Integer.MAX_VALUE, 10, false, true, true));
			target.getServer().getCommandManager().executeWithPrefix(
					target.getServer().getCommandSource(),
					"gamemode adventure " + target.getName().getString()
			);

			source.sendMessage(Text.literal("Prendeu " + target.getName().getString() + " na prisão eterna!"));
			return 1;
		} catch (Exception e) {
			source.sendError(Text.literal("Erro: " + e.getMessage()));
			return 0;
		}
	}

	private static int executeFreePrisionCommand(ServerCommandSource source, ServerPlayerEntity target) {
		try {
			if (PRISONERS.contains(target.getUuid())) {
				BlockPos prisonPos = PRISON_LOCATIONS.get(target.getUuid());
				broadcastMessage(target, "release from eternal imprisonment");

				for (int x = -1; x <= 1; x++) {
					for (int y = -1; y <= 1; y++) {
						for (int z = -1; z <= 1; z++) {
							if (x == 0 && y == 0 && z == 0) continue;
							target.getWorld().setBlockState(prisonPos.add(x, y, z), Blocks.AIR.getDefaultState());
						}
					}
				}

				PRISONERS.remove(target.getUuid());
				PRISON_LOCATIONS.remove(target.getUuid());
				target.clearStatusEffects();
				target.getServer().getCommandManager().executeWithPrefix(
						target.getServer().getCommandSource(),
						"gamemode survival " + target.getName().getString()
				);
				target.sendMessage(Text.literal("Você foi libertado da prisão eterna!"), true);

				source.sendMessage(Text.literal("Libertou " + target.getName().getString() + " da prisão eterna!"));
				return 1;
			} else {
				source.sendError(Text.literal("O jogador " + target.getName().getString() + " não está preso!"));
				return 0;
			}
		} catch (Exception e) {
			source.sendError(Text.literal("Erro: " + e.getMessage()));
			return 0;
		}
	}

	private static int executeGlitchCommand(ServerCommandSource source, ServerPlayerEntity target) {
		try {
			Vec3d pos = target.getPos();
			broadcastMessage(target, "a glitchy nightmare");

			for (int i = 0; i < 20; i++) {
				target.networkHandler.sendPacket(new BlockUpdateS2CPacket(
						new BlockPos((int)pos.x + (RANDOM.nextInt(16) - 8), (int)pos.y + (RANDOM.nextInt(16) - 8), (int)pos.z + (RANDOM.nextInt(16) - 8)),
						RANDOM.nextBoolean() ? Blocks.BEDROCK.getDefaultState() : Blocks.AIR.getDefaultState()
				));
			}

			for (int i = 0; i < 10; i++) {
				target.teleport((ServerWorld) target.getWorld(),
						pos.x + (RANDOM.nextDouble() * 5 - 2.5),
						pos.y + (RANDOM.nextDouble() * 5 - 2.5),
						pos.z + (RANDOM.nextDouble() * 5 - 2.5),
						Set.of(),
						target.getYaw(),
						target.getPitch(),
						false
				);
			}

			target.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 20 * 20, 20, false, true, true));
			target.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 20 * 20, 10, false, true, true));

			for (int i = 0; i < 20; i++) {
				target.getWorld().playSound(null, pos.x, pos.y, pos.z, SoundEvents.BLOCK_PORTAL_AMBIENT, SoundCategory.PLAYERS, 1.0f, (float)(RANDOM.nextDouble() * 2));
			}

			source.sendMessage(Text.literal("Transformou o mundo de " + target.getName().getString() + " em um pesadelo glitchy!"));
			return 1;
		} catch (Exception e) {
			source.sendError(Text.literal("Erro: " + e.getMessage()));
			return 0;
		}
	}

	private static int executeSeenCommand(ServerCommandSource source, ServerPlayerEntity target) {
		try {
			PlayerData data = PLAYER_DATA.getOrDefault(target.getUuid(), new PlayerData());
			CheatViolations violations = CHEAT_VIOLATIONS.getOrDefault(target.getUuid(), new CheatViolations());
			StringBuilder message = new StringBuilder("Dados de " + target.getName().getString() + ":\n");

			message.append("- IP: ").append(target.getIp()).append(" (Aviso: Use apenas com consentimento explícito dos jogadores)\n");
			message.append("- Ping: ").append(target.networkHandler.getLatency()).append("ms\n");
			message.append("- Client: ").append(data.clientBrand).append("\n");
			message.append("- Mods: ").append(data.mods.isEmpty() ? "Nenhum detectado (Provavelmente vanilla)" : String.join(", ", data.mods)).append("\n");
			String resourcePack = target.getServer().getResourcePackProperties()
					.map(props -> props.url() != null ? props.url() : "Custom")
					.orElse("Default");
			message.append("- Resource Pack: ").append(resourcePack).append("\n");
			message.append("- Violation History: ");
			if (violations.violationHistory.isEmpty()) {
				message.append("No violations recorded.\n");
			} else {
				message.append(violations.count).append(" violation(s) recorded.\n");
				int displayed = 0;
				for (ViolationLogEntry entry : violations.violationHistory) {
					if (displayed >= 5) break;
					message.append("  - ").append(entry.violationType)
							.append(" at ").append(entry.timestamp.format(DATE_TIME_FORMATTER)).append("\n");
					displayed++;
				}
				if (violations.violationHistory.size() > 5) {
					message.append("  ... and ").append(violations.violationHistory.size() - 5).append(" more.\n");
				}
			}

			source.sendMessage(Text.literal(message.toString()));
			LOGGER.info("Dados vistos para {}: {}", target.getName().getString(), message);
			return 1;
		} catch (Exception e) {
			source.sendError(Text.literal("Erro: " + e.getMessage()));
			return 0;
		}
	}

	public static void updateClientBrand(ServerPlayerEntity player, String brand) {
		PlayerData data = PLAYER_DATA.computeIfAbsent(player.getUuid(), k -> new PlayerData());
		data.clientBrand = brand;

		if (brand.toLowerCase().contains("fabric")) {
			data.mods.add("Fabric Loader");
		}
	}

	private static class PlayerData {
		String clientBrand = "unknown";
		List<String> mods = new ArrayList<>();
		String resourcePack = null;
	}

	private static class CheatViolations {
		int count = 0;
		long firstViolationTime = 0;
		long lastViolationTime = 0;
		long lastFlyViolationTime = 0;
		int airTicks = 0;
		int waterWalkTicks = 0;
		int blockBreaks = 0;
		int lastTick = 0;
		boolean pendingDisconnect = false;
		boolean isFalling = false;
		double fallStartY = 0;
		double lastY = 0;
		int fallTicks = 0;
		List<ViolationLogEntry> violationHistory = new ArrayList<>();
	}

	private static class ViolationLogEntry {
		final String playerName;
		final String playerUUID;
		final String violationType;
		final LocalDateTime timestamp;

		ViolationLogEntry(String playerName, String playerUUID, String violationType, LocalDateTime timestamp) {
			this.playerName = playerName;
			this.playerUUID = playerUUID;
			this.violationType = violationType;
			this.timestamp = timestamp;
		}
	}
}