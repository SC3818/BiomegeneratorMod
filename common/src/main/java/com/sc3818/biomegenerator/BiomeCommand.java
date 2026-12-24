package com.sc3818.biomegenerator;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class BiomeCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {

        dispatcher.register(Commands.literal("biomegen").requires(source ->
                source.hasPermission(2))
                .then(Commands.literal("create")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .executes(context -> {
            String name = StringArgumentType.getString(context, "name");

            if (name.matches("[a-z0-9_]+")) {
            try {
                MinecraftServer server = context.getSource().getServer();
                Path pack = server.getWorldPath(LevelResource.DATAPACK_DIR).resolve("biomegenerator");
                Files.createDirectories(pack);
                Files.writeString(pack.resolve("pack.mcmeta"), """
                        {"pack": {"pack_format": 15, "description": "created by biomegenerator"}}
                        """);
                Path biomeDir = pack.resolve("data/biomegenerator/worldgen/biome");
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
                        """
                    );
            } catch (IOException e) {
                context.getSource().sendFailure(Component.literal("Failed to write: " + e.getMessage()));
                return 0;
            } } else {
                context.getSource().sendFailure(Component.literal("<Error Syntax Dialogue>"));
                return 0;
            }

            context.getSource().sendSuccess(() -> Component.literal("Created: " + name), false);
            return 1;
                        }
                    )
                )
            )
        );
    }
}
