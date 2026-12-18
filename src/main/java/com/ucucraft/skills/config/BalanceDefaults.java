package com.ucucraft.skills.config;

import org.bukkit.plugin.Plugin;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;

/** Refreshes unedited files from earlier releases on the first start of the balance update. */
public final class BalanceDefaults {
    private static final Map<String, Set<String>> PREVIOUS = Map.ofEntries(
            Map.entry("config.yml", Set.of("6b7ca350279c10d6914babe60a56c0d2006711409f06bcbb0c9a8099daba8a24",
                    "c3addff25e41f67039d2386b8918fbc3d65a300f1a30d69e9b9aeb0cebb618d6",
                    "c4c4127201776697b25987fc2058c4908e7531cb9e33e73a10ede6b66006176f",
                    "2a31edf4e0d5f835015858dc7b0efa049368c6f1f0b988acb6ed56d9d25276f2",
                    "f7987036007554a539bc68b194cb8e3eff0884f3859a4010ed662bc5bc571be5")),
            Map.entry("lang/en.yml", Set.of("a74ee955c4adf0160a28a2c574e15f59a17477a9ebfb07872f2db8d547b08956",
                    "4ffc91014edb46de76d3489c78c648aad7de16e6b04d354bf1229d1478c9b471",
                    "7d4a69e75ebd3f5373c4dc05eca45cb33f3ff87feaee4b232406660d225bfb84",
                    "f987c3bdc41f8afa513757e7314311c144cab3ccceac3045ee00c426690b5bdb")),
            Map.entry("lang/uk.yml", Set.of("bab2f1cfe38bcdb3502fa88f3a73c698c441a2fd67c4363086f0f5def2369e5c",
                    "be5f301bbb2de4323e607aa44b169f7efe59c1f9702c18a8241f36c66bf931b4",
                    "1f40ec6881ca75ee1b03a269d980e6c43b210ad27d44fc5c77d7e597c4ab4120",
                    "43dfb569a692e6ebce365143f56f2e7f513f9f9be0328709eb66144edfcb63bf")),
            Map.entry("runes/tide.yml", Set.of("36a19f8a8053d7e893cf0854c781b82f506b56aeb516f70453a3033e04eaa4d7")),
            Map.entry("runes/ward.yml", Set.of("b2c341ecc273b33ffef952c94f728772a6e337f499050d417fcfa8dbb8496c30")),
            Map.entry("runes/coast.yml", Set.of("5cc0be2e6c43d2b0b1683e6634a29259820b25894fdd48e892bbe1f5528ab35f")),
            Map.entry("runes/shaper.yml", Set.of("993b3172c48cd30860e1422d985ddaab44e8dfea6b0a29b4898d97880c02408b")),
            Map.entry("runes/flow.yml", Set.of("5a16eedcf89bb8a772abaf9cdf51bcd36d1aa523949e55c42b473e7800f6355c")),
            Map.entry("runes/wayfinder.yml", Set.of("3639fe990ede2f4807b6d09e9cf9e5d4303591abccdf9638415fde8e92d13286")),
            Map.entry("modifiers/positive/brutal.yml", Set.of("b227d3e8e702615afef8a0c7a93a825831f157e2411ea207e5e18cf8b50bbc58")),
            Map.entry("modifiers/positive/hawkeye.yml", Set.of("c59e6190178de193c7072fee356d6e98aacff6aacb3cf1ac632995cadd659330")),
            Map.entry("modifiers/positive/keen.yml", Set.of("3b269525e45bf7b899e601800557aa833d559d0d973b294f3d6a59a561fe8c72")),
            Map.entry("modifiers/positive/precise.yml", Set.of("857278f7f70aa08710d88600d08c76264d78cb5f063f090100cfb77733a4fe05")),
            Map.entry("modifiers/positive/rapid.yml", Set.of("8c63778542dfb6e8bf862e1060de25d3bb2123bf3a9b5fcf6dfe620eec80a4f9")),
            Map.entry("modifiers/positive/reinforced.yml", Set.of("c44cd42d52c9fa5e5ca6e1abd45afdb69d537fc8fbb0e426bd9425ba28881ec6")),
            Map.entry("modifiers/positive/warding.yml", Set.of("13bd4e14ce534a63270e985ab5f43ac97fa69ac06333c8faf19e29b701fad4bb"))
    );

    private BalanceDefaults() {}

    public static void upgrade(Plugin plugin) {
        for (var entry : PREVIOUS.entrySet()) {
            String name = entry.getKey();
            Path target = plugin.getDataFolder().toPath().resolve(name);
            if (!Files.isRegularFile(target)) {
                continue;
            }
            try {
                String content = Files.readString(target).replace("\r\n", "\n");
                byte[] hash = MessageDigest.getInstance("SHA-256").digest(content.getBytes(StandardCharsets.UTF_8));
                String checksum = HexFormat.of().formatHex(hash);
                if (!entry.getValue().contains(checksum)) {
                    continue;
                }
                try (var resource = plugin.getResource(name)) {
                    if (resource == null) {
                        throw new IOException("Missing bundled " + name);
                    }
                    Path tmp = Files.createTempFile(target.getParent(), ".skills-", ".tmp");
                    try {
                        Files.copy(resource, tmp, StandardCopyOption.REPLACE_EXISTING);
                        Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                    } finally {
                        Files.deleteIfExists(tmp);
                    }
                }
                plugin.getLogger().info("Updated stock balance file " + name);
            } catch (IOException ex) {
                plugin.getLogger().warning("Could not upgrade " + name + ": " + ex.getMessage());
            } catch (NoSuchAlgorithmException ex) {
                throw new IllegalStateException(ex);
            }
        }
    }
}
