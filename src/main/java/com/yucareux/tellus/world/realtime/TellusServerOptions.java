package com.yucareux.tellus.world.realtime;

import com.yucareux.tellus.Tellus;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Options an operator sets for one world with /tellus config, kept in tellus/server-options.properties in the
 * world folder so they survive restarts. Unlike the world's generator settings they can change on a world that
 * already exists.
 */
public final class TellusServerOptions {
   static final String RELATIVE_PATH = "tellus/server-options.properties";
   private static final String LOCAL_TIME = "local_time";
   private final Path file;
   private volatile boolean localTime;

   private TellusServerOptions(Path file, boolean localTime) {
      this.file = file;
      this.localTime = localTime;
   }

   public static TellusServerOptions load(MinecraftServer server) {
      return load(server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().resolve(RELATIVE_PATH));
   }

   static TellusServerOptions load(Path file) {
      Properties properties = new Properties();
      if (Files.isRegularFile(file)) {
         try (InputStream input = Files.newInputStream(file)) {
            properties.load(input);
         } catch (IOException error) {
            Tellus.LOGGER.warn("Failed to read Tellus server options from {}", file, error);
         }
      }

      return new TellusServerOptions(file, Boolean.parseBoolean(properties.getProperty(LOCAL_TIME, "false").trim()));
   }

   public Path file() {
      return this.file;
   }

   public boolean localTime() {
      return this.localTime;
   }

   public boolean setLocalTime(boolean localTime) {
      this.localTime = localTime;
      return this.save();
   }

   private boolean save() {
      Properties properties = new Properties();
      properties.setProperty(LOCAL_TIME, Boolean.toString(this.localTime));
      try {
         Files.createDirectories(this.file.getParent());
         Path temporary = this.file.resolveSibling(this.file.getFileName() + ".tmp");
         try (OutputStream output = Files.newOutputStream(temporary)) {
            properties.store(output, "Tellus server options, changed with /tellus config");
         }

         Files.move(temporary, this.file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         return true;
      } catch (IOException error) {
         Tellus.LOGGER.warn("Failed to save Tellus server options to {}", this.file, error);
         return false;
      }
   }
}
