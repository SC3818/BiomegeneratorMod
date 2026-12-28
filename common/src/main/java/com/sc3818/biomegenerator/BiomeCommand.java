package com.sc3818.biomegenerator;

import com.google.gson.JsonObject;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class BiomeCommand {

    public static Path packPath(MinecraftServer server) {
        return server.getWorldPath(LevelResource.DATAPACK_DIR).resolve("biomegenerator");
    }

    public static Path biomePath(Path packDir) {
        return packDir.resolve("data/biomegenerator/worldgen/biome");
    }

    public static List<String> biomeName(MinecraftServer server) {
        List<String> biomeNames = new ArrayList<>();
        Path pack = packPath(server);
        Path biomeDir = biomePath(pack);

        try (var files = Files.list(biomeDir)) {
            for (Path file : files.toList()) {
                biomeNames.add(file.getFileName().toString().replace(".json", ""));
            }
        } catch (IOException e) {

        }

        return biomeNames;
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {

        dispatcher.register(Commands.literal("biomegen").requires(source -> source.hasPermission(2))
                .then(Commands.literal("create")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .executes(context -> {
                                    String name = StringArgumentType.getString(context, "name");

                                    if (!name.matches("[a-z0-9_]+")) {
                                        context.getSource().sendFailure(Component.literal("<Error Syntax Dialogue>"));
                                        return 0;
                                    }
                                    try {
                                        MinecraftServer server = context.getSource().getServer();
                                        Path pack = packPath(server);
                                        Files.createDirectories(pack);
                                        Files.writeString(pack.resolve("pack.mcmeta"), """
                                                {"pack": {"pack_format": 15, "description": "created by biomegenerator"}}
                                                """);
                                        Path biomeDir = biomePath(pack);
                                        Files.createDirectories(biomeDir);
                                        Files.writeString(biomeDir.resolve(name + ".json"), """
                                                {
                                                  "has_precipitation": true,
                                                  "temperature": 0.8,
                                                  "downfall": 0.4,
                                                  "effects": {
                                                    "sky_color": 7907327,
                                                    "fog_color": 12638463,
                                                    "water_color": 4159204,
                                                    "water_fog_color": 329011
                                                  },
                                                  "spawners": {},
                                                  "spawn_costs": {},
                                                  "carvers": {},
                                                  "features": []
                                                }
                                                """);
                                    } catch (IOException e) {
                                        context.getSource().sendFailure(Component.literal("Failed to write: " + e.getMessage()));
                                        return 0;
                                    }

                                    context.getSource().sendSuccess(() -> Component.literal("Created: " + name), false);
                                    return 1;
                                })))
                .then(Commands.literal("list")
                        .executes(context -> {
                            MinecraftServer server = context.getSource().getServer();
                            Path pack = packPath(server);
                            Path biomeDir = biomePath(pack);
                            if (!Files.exists(biomeDir)) {
                                context.getSource().sendSuccess(() -> Component.literal("<Nothing>"), false);
                                return 1;
                            }
                            try (var files = Files.list(biomeDir)) {

                                for (Path file : files.toList()) {
                                    String fileName = file.getFileName().toString().replace(".json", "");
                                    context.getSource().sendSuccess(() -> Component.literal(fileName), false);
                                }
                            } catch (IOException e) {
                                context.getSource().sendFailure(Component.literal("<Something went wrong>"));
                                return 0;
                            }
                            return 1;
                        })
                )
                .then(Commands.literal("remove")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .suggests(((context, builder) -> SharedSuggestionProvider.suggest(biomeName(context.getSource().getServer()), builder)))
                                .executes(context -> {
                                            String name = StringArgumentType.getString(context, "name");
                                            MinecraftServer server = context.getSource().getServer();
                                            Path pack = packPath(server);
                                            Path biomeDir = biomePath(pack);
                                            Path file = biomeDir.resolve(name + ".json");
                                            if (!Files.exists(file)) {
                                                context.getSource().sendSuccess(() -> Component.literal("<Nothing>"), false);
                                                return 0;
                                            }
                                            try {
                                                Files.delete(file);
                                            } catch (IOException e) {
                                                context.getSource().sendFailure(Component.literal("ERROR"));
                                                return 0;
                                            }
                                            context.getSource().sendSuccess(() -> Component.literal("Removed: " + name), false);
                                            return 1;
                                        }
                                )
                        )
                )
                .then(Commands.literal("set")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .suggests(((context, builder) -> SharedSuggestionProvider.suggest(biomeName(context.getSource().getServer()), builder)))
                                .then(Commands.argument("keys", StringArgumentType.word())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(new String[]{"temperature", "downfall", "water_color", "sky_color", "water_fog_color", "fog_color", "grass_color", "foliage_color"}, builder))
                                        .then(Commands.argument("value", StringArgumentType.word())
                                                .executes(context -> {
                                                            String name = StringArgumentType.getString(context, "name");
                                                            String keys = StringArgumentType.getString(context, "keys");
                                                            if (!keys.equals("temperature") && !keys.equals("downfall") && !keys.equals("water_color") && !keys.equals("sky_color") && !keys.equals("water_fog_color") && !keys.equals("fog_color") && !keys.equals("grass_color") && !keys.equals("foliage_color")) {
                                                                context.getSource().sendFailure(Component.literal("<Error Syntax Dialogue>"));
                                                                return 0;
                                                            }
                                                            String valueString = StringArgumentType.getString(context, "value");
                                                            Number value;
                                                            try {
                                                                if (keys.endsWith("_color")) {
                                                                    value = Integer.parseInt(valueString, 16);
                                                                } else {
                                                                    value = Float.parseFloat(valueString);
                                                                }
                                                            } catch (NumberFormatException e) {
                                                                context.getSource().sendFailure(Component.literal("<Error Syntax Dialogue>"));
                                                                return 0;
                                                            }
                                                            MinecraftServer server = context.getSource().getServer();
                                                            Path pack = packPath(server);
                                                            Path biomeDir = biomePath(pack);
                                                            Path file = (biomeDir.resolve(name + ".json"));
                                                            if (!Files.exists(file)) {
                                                                context.getSource().sendSuccess(() -> Component.literal("<Nothing>"), false);
                                                                return 0;
                                                            }
                                                            try {
                                                                String readJson = Files.readString(file);
                                                                JsonObject jsonObject = GsonHelper.parse(readJson);
                                                                JsonObject effectsJson = jsonObject.getAsJsonObject("effects");
                                                                if (keys.endsWith("_color")) {
                                                                    effectsJson.addProperty(keys, value);
                                                                } else {
                                                                    jsonObject.addProperty(keys, value);
                                                                }
                                                                Files.writeString(file, jsonObject.toString());
                                                                context.getSource().sendSuccess(() -> Component.literal("changed: " + keys + " to " + value), false);
                                                            } catch (IOException e) {
                                                                context.getSource().sendFailure(Component.literal("ERROR WHILE READING"));
                                                                return 0;
                                                            }
                                                            return 1;
                                                        }
                                                )
                                        )
                                )
                        )
                )
        );
    }
}
